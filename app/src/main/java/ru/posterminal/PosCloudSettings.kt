package ru.posterminal

import android.content.Context

/**
 * Хранение настроек обмена с POSCloud Server.
 *
 * Настройки лежат в SharedPreferences приложения: токен устройства не попадает
 * ни в файлы проекта, ни в репозиторий.
 */
class PosCloudSettings(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Текущая конфигурация. */
    fun load(): PosCloudConfig = PosCloudConfig(
        host = prefs.getString(KEY_HOST, "") ?: "",
        port = prefs.getInt(KEY_PORT, 8090),
        tls = prefs.getBoolean(KEY_TLS, true),
        fingerprint = prefs.getString(KEY_FP, "") ?: "",
        token = prefs.getString(KEY_TOKEN, "") ?: "",
        inDir = prefs.getString(KEY_IN, "tsd/in") ?: "tsd/in",
        outDir = prefs.getString(KEY_OUT, "tsd/out") ?: "tsd/out",
        deviceName = prefs.getString(KEY_DEVICE, defaultDeviceName()) ?: defaultDeviceName()
    )

    /** Сохраняет конфигурацию целиком. */
    fun save(config: PosCloudConfig) {
        prefs.edit()
            .putString(KEY_HOST, config.host)
            .putInt(KEY_PORT, config.port)
            .putBoolean(KEY_TLS, config.tls)
            .putString(KEY_FP, config.fingerprint)
            .putString(KEY_TOKEN, config.token)
            .putString(KEY_IN, config.inDir)
            .putString(KEY_OUT, config.outDir)
            .putString(KEY_DEVICE, config.deviceName)
            .apply()
    }

    /** Код подключения, сохранённый провижинингом (одноразовый). */
    fun pairCode(): String = prefs.getString(KEY_CODE, "") ?: ""

    /** Запоминает код подключения из файла провижининга. */
    fun setPairCode(code: String) {
        prefs.edit().putString(KEY_CODE, code).apply()
    }

    /**
     * Импортирует настройки из файла провижининга `poscloud.json`
     * (его можно положить в `Android/data/ru.posterminal/files/` по USB).
     *
     * @return конфиг, если файл прочитан, иначе null
     */
    fun importProvisioning(file: java.io.File): PosCloudConfig? {
        if (!file.isFile) return null
        return try {
            val o = org.json.JSONObject(file.readText(Charsets.UTF_8))
            val cfg = PosCloudConfig(
                host = o.optString("host"),
                port = o.optInt("port", 8090),
                tls = o.optBoolean("tls", true),
                fingerprint = o.optString("fingerprint"),
                token = o.optString("token").ifBlank { load().token },
                inDir = o.optString("inDir", "tsd/in"),
                outDir = o.optString("outDir", "tsd/out"),
                deviceName = o.optString("deviceName", defaultDeviceName())
            )
            save(cfg)
            val code = o.optString("code")
            if (code.isNotEmpty()) setPairCode(code)
            cfg
        } catch (e: Exception) {
            null
        }
    }

    /** Имя устройства по умолчанию: модель ТСД, чтобы различать терминалы на сервере. */
    fun defaultDeviceName(): String = "POSTerminal-" + android.os.Build.MODEL

    private companion object {
        const val PREFS = "poscloud"
        const val KEY_HOST = "host"
        const val KEY_PORT = "port"
        const val KEY_TLS = "tls"
        const val KEY_FP = "fingerprint"
        const val KEY_TOKEN = "token"
        const val KEY_IN = "inDir"
        const val KEY_OUT = "outDir"
        const val KEY_DEVICE = "device"
        const val KEY_CODE = "pairCode"
    }
}
