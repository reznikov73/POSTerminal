package ru.posterminal

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.concurrent.Executors

/**
 * Экран обмена с POSCloud Server.
 *
 * Здесь терминал подключается по коду, проверяет связь, забирает файлы из папки `in/`
 * и отправляет результаты в `out/`. Обмен идёт по HTTP(S) напрямую с сервером —
 * приложению не нужны ни общие папки, ни разрешения на чужой диск.
 */
class SyncActivity : Activity() {

    private lateinit var settings: PosCloudSettings
    private lateinit var db: DocumentDb

    private lateinit var hostField: EditText
    private lateinit var portField: EditText
    private lateinit var fpField: EditText
    private lateinit var inField: EditText
    private lateinit var outField: EditText
    private lateinit var deviceField: EditText
    private lateinit var codeField: EditText
    private lateinit var tlsCheck: CheckBox
    private lateinit var status: TextView
    private lateinit var log: TextView
    private lateinit var buttons: MutableList<Button>

    private val io = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private val logLines = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = PosCloudSettings(this)
        db = DocumentDb(this)
        buildUi()

        // провижининг: если по USB положили poscloud.json — забираем настройки и код
        val provisioning = java.io.File(getExternalFilesDir(null), "poscloud.json")
        settings.importProvisioning(provisioning)
        fillFrom(settings.load())
        val savedCode = settings.pairCode()
        if (savedCode.isNotEmpty()) codeField.setText(savedCode)
    }

    override fun onDestroy() {
        super.onDestroy()
        io.shutdown()
    }

    // -------------------------------------------------------------- интерфейс

    private fun buildUi() {
        buttons = ArrayList()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(237, 242, 247))
        }

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(12), dp(4))
        }
        head.addView(Button(this, null, 0).apply {
            text = "←"
            textSize = 16f
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener { finish() }
        })
        head.addView(TextView(this).apply {
            text = "Обмен с сервером"
            textSize = 16f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.rgb(15, 23, 42))
            setPadding(dp(6), 0, 0, 0)
        })
        root.addView(head)

        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }

        codeField = field(form, "Код подключения (poscloud://… или pcp_…)", "")
        deviceField = field(form, "Имя терминала", "")
        hostField = field(form, "Адрес сервера", "")
        portField = field(form, "Порт", "")
        fpField = field(form, "Отпечаток сертификата SHA-256", "")

        tlsCheck = CheckBox(this).apply { text = "HTTPS (TLS)"; textSize = 12f }
        form.addView(tlsCheck)

        inField = field(form, "Папка входящих", "")
        outField = field(form, "Папка результатов", "")

        status = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.rgb(100, 116, 139))
            setPadding(0, dp(4), 0, 0)
        }
        form.addView(status)

        root.addView(
            ScrollView(this).apply { addView(form) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        )

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(4))
        }
        actions.addView(button("Подключиться по коду") { onPair() })
        actions.addView(button("Проверить связь") { onCheck() })
        actions.addView(button("Получить из папки входящих") { onPull() })
        actions.addView(button("Отправить результаты") { onPush() })
        root.addView(actions)

        log = TextView(this).apply {
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.rgb(51, 65, 85))
            setPadding(dp(12), dp(6), dp(12), dp(12))
        }
        val scroll = ScrollView(this).apply { addView(log) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(120)))

        setContentView(root)
    }

    private fun field(parent: LinearLayout, hint: String, value: String): EditText {
        val edit = EditText(this).apply {
            this.hint = hint
            setText(value)
            textSize = 12f
            setSingleLine()
        }
        parent.addView(edit)
        return edit
    }

    private fun button(text: String, onClick: () -> Unit): Button =
        Button(this, null, 0).apply {
            this.text = text
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(37, 99, 235))
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnClickListener { if (isEnabled) onClick() }
            buttons.add(this)
        }.also { it.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(6) } }

    private fun fillFrom(cfg: PosCloudConfig) {
        hostField.setText(cfg.host)
        portField.setText(cfg.port.toString())
        fpField.setText(cfg.fingerprint)
        inField.setText(cfg.inDir)
        outField.setText(cfg.outDir)
        deviceField.setText(cfg.deviceName)
        tlsCheck.isChecked = cfg.tls
        status.text = if (cfg.token.isBlank()) "не подключено" else "токен сохранён"
    }

    private fun readConfig(): PosCloudConfig {
        val current = settings.load()
        return current.copy(
            host = hostField.text.toString().trim(),
            port = portField.text.toString().trim().toIntOrNull() ?: 8090,
            tls = tlsCheck.isChecked,
            fingerprint = fpField.text.toString().trim(),
            inDir = inField.text.toString().trim().ifBlank { "tsd/in" },
            outDir = outField.text.toString().trim().ifBlank { "tsd/out" },
            deviceName = deviceField.text.toString().trim().ifBlank { settings.defaultDeviceName() }
        )
    }

    // --------------------------------------------------------------- действия

    private fun onPair() {
        val code = codeField.text.toString().trim()
        if (code.isEmpty()) {
            toast("Вставьте код подключения")
            return
        }
        val fromCode = PosCloudApi.parseCode(code)
        val cfg = (if (fromCode != null) fromCode.copy(deviceName = readConfig().deviceName, inDir = readConfig().inDir, outDir = readConfig().outDir) else readConfig())
        runTask("подключение по коду") {
            val api = PosCloudApi(cfg)
            val paired = api.pair(PosCloudApi.extractCode(code), cfg.deviceName)
            settings.save(paired)
            settings.setPairCode("")
            val user = PosCloudApi(paired).whoami()
            ui.post {
                codeField.setText("")
                fillFrom(paired)
                append("подключено: пользователь $user, терминал ${paired.deviceName}")
                toast("Подключено: $user")
            }
        }
    }

    private fun onCheck() {
        val cfg = readConfig().also { settings.save(it) }
        runTask("проверка связи") {
            val user = PosCloudApi(cfg).whoami()
            val files = PosCloudApi(cfg).list()
            val incoming = files.count { it.name.startsWith(cfg.inDir.trimEnd('/') + "/") }
            ui.post {
                status.text = "связь есть, пользователь $user"
                append("связь есть: $user; файлов на сервере ${files.size}, во входящих $incoming")
            }
        }
    }

    private fun onPull() {
        val cfg = readConfig().also { settings.save(it) }
        val api = PosCloudApi(cfg)
        runTask("приём файлов") {
            val user = api.whoami()
            val prefix = cfg.inDir.trimEnd('/') + "/"
            val files = api.list().filter {
                it.name.startsWith(prefix) && (it.name.endsWith(".json") || it.name.endsWith(".xml"))
            }
            ui.post { append("пользователь $user, во входящих файлов: ${files.size}") }

            var imported = 0
            for (remote in files) {
                val name = remote.name.substringAfterLast('/')
                val tmp = File(cacheDir, "incoming-" + name)
                try {
                    api.download(remote.name, tmp)
                    val doc = DocumentParser.parse(tmp.readText(Charsets.UTF_8))
                    val fresh = db.saveDocument(doc)
                    api.delete(remote.name)
                    imported++
                    ui.post { append((if (fresh) "+ " else "~ ") + doc.number + " (${doc.items.size} строк)") }
                } catch (e: Exception) {
                    ui.post { append("! $name: ${e.message}") }
                } finally {
                    tmp.delete()
                }
            }
            ui.post { append("импортировано: $imported из ${files.size}") }
        }
    }

    private fun onPush() {
        val cfg = readConfig().also { settings.save(it) }
        val api = PosCloudApi(cfg)
        runTask("отправка результатов") {
            val pending = db.pendingUpload()
            ui.post { append("к отправке: ${pending.size}") }
            var sent = 0
            for (id in pending) {
                val doc = db.load(id) ?: continue
                val state = db.state(id) ?: continue
                val json = DocumentWriter.toJson(doc, state)
                val tmp = File(cacheDir, "$id.json")
                try {
                    tmp.writeText(json, Charsets.UTF_8)
                    api.upload(cfg.outDir.trimEnd('/') + "/$id.json", tmp)
                    db.markUploaded(id)
                    sent++
                    ui.post { append("↑ ${doc.number} → ${cfg.outDir}/$id.json") }
                } catch (e: Exception) {
                    ui.post { append("! ${doc.number}: ${e.message}") }
                } finally {
                    tmp.delete()
                }
            }
            ui.post { append("отправлено: $sent из ${pending.size}") }
        }
    }

    // --------------------------------------------------------------- служебное

    private fun runTask(label: String, block: () -> Unit) {
        setBusy(true)
        ui.post { append("— $label") }
        io.execute {
            try {
                block()
            } catch (e: Exception) {
                ui.post { append("ОШИБКА: ${e.message}") }
            } finally {
                ui.post { setBusy(false) }
            }
        }
    }

    private fun setBusy(busy: Boolean) {
        for (b in buttons) b.isEnabled = !busy
    }

    private fun append(line: String) {
        android.util.Log.i("POSTerminalSync", line)
        logLines.add(line)
        while (logLines.size > 200) logLines.removeAt(0)
        log.text = logLines.joinToString("\n")
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun dp(value: Int): Int = Math.round(value * resources.displayMetrics.density)
}
