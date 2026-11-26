package ru.posterminal

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/** Настройки подключения к POSCloud Server. */
data class PosCloudConfig(
    val host: String = "",
    val port: Int = 8090,
    val tls: Boolean = true,
    /** SHA-256 отпечаток сертификата сервера, hex без разделителей; пусто — не проверять. */
    val fingerprint: String = "",
    val token: String = "",
    val inDir: String = "tsd/in",
    val outDir: String = "tsd/out",
    val deviceName: String = "POSTerminal"
) {
    val baseUrl: String
        get() = (if (tls) "https" else "http") + "://" + host + ":" + port
}

/** Файл в хранилище пользователя на сервере. */
data class RemoteFile(val name: String, val size: Long, val mtime: Long)

/** Ошибка обмена с сервером (текст пригоден для показа пользователю). */
class PosCloudException(message: String) : Exception(message)

/**
 * Тонкий клиент POSCloud Server: пара, список, скачивание, загрузка, удаление.
 *
 * Используется только простой файловый API (`/pair`, `/whoami`, `/list`,
 * `/download`, `/upload`, `/delete`); блок-протокол синхронизации не нужен —
 * терминал работает как почтовый ящик в своей подпапке.
 */
class PosCloudApi(private val cfg: PosCloudConfig) {

    /**
     * Обменивает код подключения на постоянный токен устройства.
     *
     * @param code код вида `poscloud://connect?...` или сам `pcp_…`
     * @param deviceName имя устройства, которое увидит пользователь на сервере
     * @return новый конфиг с заполненным токеном
     */
    fun pair(code: String, deviceName: String): PosCloudConfig {
        val normalized = normalizeCode(code)
        val body = JSONObject()
            .put("code", normalized.second)
            .put("deviceName", deviceName)
        val json = request("/pair", method = "POST", json = body)
        val token = json.optString("token")
        if (token.isBlank()) throw PosCloudException(json.optString("error", "сервер не вернул токен"))
        return cfg.copy(
            host = normalized.first ?: cfg.host,
            token = token,
            deviceName = deviceName
        )
    }

    /** Проверяет токен и возвращает имя пользователя. */
    fun whoami(): String {
        val json = request("/whoami", method = "GET")
        val name = json.optString("name").ifBlank { json.optString("userName") }.ifBlank { json.optString("user") }
        if (name.isBlank()) throw PosCloudException("токен не принят сервером")
        return name
    }

    /** Список файлов пользователя (относительные пути). */
    fun list(): List<RemoteFile> {
        val json = request("/list", method = "GET")
        val arr = json.optJSONArray("files") ?: return emptyList()
        val out = ArrayList<RemoteFile>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                RemoteFile(
                    name = o.optString("name"),
                    size = o.optLong("size"),
                    mtime = o.optLong("mtime")
                )
            )
        }
        return out
    }

    /** Скачивает файл в [dest]. */
    fun download(name: String, dest: File) {
        val conn = open("/download?name=" + encode(name), "GET")
        try {
            val code = conn.responseCode
            if (code != 200) throw PosCloudException("скачивание $name: HTTP $code " + errorText(conn))
            dest.outputStream().use { out -> conn.inputStream.use { it.copyTo(out) } }
        } finally {
            conn.disconnect()
        }
    }

    /** Загружает файл [src] как [name]. */
    fun upload(name: String, src: File) {
        val conn = open("/upload?name=" + encode(name), "POST")
        try {
            conn.setRequestProperty("Content-Type", "application/octet-stream")
            conn.setFixedLengthStreamingMode(src.length())
            conn.doOutput = true
            conn.outputStream.use { out -> src.inputStream().use { it.copyTo(out) } }
            val code = conn.responseCode
            if (code !in 200..299) throw PosCloudException("загрузка $name: HTTP $code " + errorText(conn))
        } finally {
            conn.disconnect()
        }
    }

    /** Удаляет файл на сервере. */
    fun delete(name: String) {
        val conn = open("/delete?name=" + encode(name), "DELETE")
        try {
            val code = conn.responseCode
            if (code !in 200..299 && code != 404) throw PosCloudException("удаление $name: HTTP $code " + errorText(conn))
        } finally {
            conn.disconnect()
        }
    }

    // --------------------------------------------------------------- служебное

    private fun request(path: String, method: String, json: JSONObject? = null): JSONObject {
        val conn = open(path, method)
        try {
            if (json != null) {
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                conn.outputStream.use { it.write(json.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val text = if (code in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                errorText(conn)
            }
            if (code !in 200..299) {
                throw PosCloudException("HTTP $code: " + parseError(text))
            }
            return try {
                JSONObject(text)
            } catch (e: Exception) {
                throw PosCloudException("ответ сервера не JSON: " + text.take(120))
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun open(path: String, method: String): HttpURLConnection {
        if (cfg.host.isBlank()) throw PosCloudException("не задан адрес сервера")
        val url = URL(cfg.baseUrl + path)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 15_000
        conn.readTimeout = 60_000
        conn.setRequestProperty("Authorization", "Bearer " + cfg.token)
        conn.setRequestProperty("Accept", "application/json")

        if (conn is HttpsURLConnection) {
            conn.sslSocketFactory = sslContext().socketFactory
            conn.hostnameVerifier = HostnameVerifier { _, _ -> true }
        }
        return conn
    }

    /** TLS-контекст с проверкой отпечатка сертификата прямо в момент рукопожатия. */
    private fun sslContext(): SSLContext {
        val expected = cfg.fingerprint.replace(":", "").trim()
        val trust = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                if (expected.isEmpty()) return
                val cert = chain?.firstOrNull()
                    ?: throw java.security.cert.CertificateException("сервер не прислал сертификат")
                val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
                val actual = digest.joinToString("") { "%02x".format(it) }
                if (!actual.equals(expected, ignoreCase = true)) {
                    throw java.security.cert.CertificateException("отпечаток сертификата не совпадает")
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })
        val ctx = SSLContext.getInstance("TLS")
        ctx.init(null, trust, java.security.SecureRandom())
        return ctx
    }

    private fun errorText(conn: HttpURLConnection): String = try {
        conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    } catch (e: Exception) {
        ""
    }

    private fun parseError(text: String): String = try {
        JSONObject(text).optString("error").ifBlank { text.take(160) }
    } catch (e: Exception) {
        text.take(160)
    }

    private fun encode(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun normalizeCode(raw: String): Pair<String?, String> = Pair(parseCode(raw)?.host, extractCode(raw))

    companion object {
        /** Достаёт сам код из ссылки `poscloud://connect?…` или строки `pcp_…`. */
        fun extractCode(raw: String): String {
            val text = raw.trim()
            if (!text.startsWith("poscloud://")) return text
            return params(text)["code"].orEmpty()
        }

        /**
         * Разбирает ссылку подключения в конфиг (без токена).
         *
         * @return конфиг с host/port/tls/отпечатком или null, если передали просто код
         */
        fun parseCode(raw: String): PosCloudConfig? {
            val text = raw.trim()
            if (!text.startsWith("poscloud://")) return null
            val p = params(text)
            val host = p["host"].orEmpty()
            if (host.isEmpty()) return null
            return PosCloudConfig(
                host = host,
                port = p["port"]?.toIntOrNull() ?: 8090,
                tls = p["tls"] != "0",
                fingerprint = p["fp"].orEmpty()
            )
        }

        private fun params(link: String): Map<String, String> {
            val query = link.substringAfter("?", "")
            val map = HashMap<String, String>()
            for (part in query.split("&")) {
                val i = part.indexOf('=')
                if (i > 0) {
                    map[part.substring(0, i)] = java.net.URLDecoder.decode(part.substring(i + 1), "UTF-8")
                }
            }
            return map
        }
    }
}
