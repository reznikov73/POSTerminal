package ru.posterminal

import android.app.Activity
import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

/**
 * Форма документа: шапка, табличная часть и сканирование.
 *
 * Повторяет привычную по 1С картину: сверху реквизиты и прогресс, ниже строки
 * номенклатуры с количеством по учёту и по факту. Скан находится в табличной
 * части по штрихкоду и увеличивает факт на 1.
 */
class DocumentActivity : Activity() {

    private lateinit var db: DocumentDb
    private lateinit var uuid: String

    private lateinit var title: TextView
    private lateinit var subtitle: TextView
    private lateinit var progressText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var lastScan: TextView
    private lateinit var actionButton: Button
    private lateinit var undoButton: Button
    private lateinit var list: ListView
    private lateinit var adapter: ItemAdapter

    private val io = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())

    private var header: DocHeader? = null
    private var status: Int = DocumentDb.STATUS_NEW

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            onScanIntent(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        uuid = intent.getStringExtra(EXTRA_UUID).orEmpty()
        db = DocumentDb(this)
        adapter = ItemAdapter(ArrayList())
        buildUi()
        if (uuid.isEmpty()) {
            toast("Документ не передан")
            finish()
            return
        }
        reload()
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter(ACTION_DECODE)
        try {
            registerReceiver(receiver, filter)
        } catch (e: Exception) {
            toast("Нет подписки на сканер: ${e.message}")
        }
        reload()
    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        io.shutdown()
    }

    // ------------------------------------------------------------------ UI

    private fun buildUi() {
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
        val headText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), 0, 0, 0)
        }
        title = TextView(this).apply {
            textSize = 16f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.rgb(15, 23, 42))
        }
        subtitle = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.rgb(100, 116, 139))
        }
        headText.addView(title)
        headText.addView(subtitle)
        head.addView(headText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(head)

        // прогресс
        val progressBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        progressText = TextView(this).apply {
            textSize = 13f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.rgb(37, 99, 235))
        }
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
        }
        progressBox.addView(progressText)
        progressBox.addView(progressBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(10)
        ).apply { topMargin = dp(4) })
        root.addView(progressBox, rowParams())

        // последний скан
        lastScan = TextView(this).apply {
            text = "Отсканируйте штрихкод"
            textSize = 18f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(15, 23, 42))
            setBackgroundColor(Color.WHITE)
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }
        root.addView(lastScan, rowParams().apply { topMargin = dp(6) })

        // кнопки
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        actionButton = makeButton("Начать работу", Color.rgb(37, 99, 235)) { onAction() }
        undoButton = makeButton("Отменить скан", Color.rgb(148, 163, 184)) { onUndo() }
        buttons.addView(actionButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f).apply { rightMargin = dp(6) })
        buttons.addView(undoButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(buttons)

        // табличная часть
        list = ListView(this).apply {
            divider = null
            dividerHeight = 0
            setBackgroundColor(Color.WHITE)
        }
        list.adapter = adapter
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
    }

    private fun makeButton(text: String, color: Int, onClick: () -> Unit): Button =
        Button(this, null, 0).apply {
            this.text = text
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(color)
            setPadding(dp(6), dp(8), dp(6), dp(8))
            setOnClickListener { onClick() }
        }

    // -------------------------------------------------------------- данные

    private fun reload() {
        io.execute {
            val doc = db.load(uuid)
            val progress = db.progress(uuid)
            val h = db.header(uuid)
            ui.post {
                if (doc == null) {
                    toast("Документ не найден")
                    finish()
                    return@post
                }
                header = h
                status = h?.status ?: DocumentDb.STATUS_NEW
                title.text = "${doc.number} от ${doc.date}"
                subtitle.text = "${doc.warehouseName}  ·  ${doc.title}"
                adapter.items = doc.items
                adapter.notifyDataSetChanged()
                updateProgress(progress.first, progress.second)
                updateButtons()
            }
        }
    }

    private fun updateProgress(total: Int, counted: Int) {
        val percent = if (total > 0) counted * 100 / total else 0
        progressText.text = "Просчитано $counted из $total ($percent%)"
        progressBar.progress = percent
    }

    private fun updateButtons() {
        when (status) {
            DocumentDb.STATUS_NEW -> {
                actionButton.text = "Начать работу"
                actionButton.isEnabled = true
                actionButton.setBackgroundColor(Color.rgb(37, 99, 235))
            }
            DocumentDb.STATUS_WORK -> {
                actionButton.text = "Закончить сбор"
                actionButton.isEnabled = true
                actionButton.setBackgroundColor(Color.rgb(22, 163, 74))
            }
            else -> {
                actionButton.text = "Сбор завершён"
                actionButton.isEnabled = false
                actionButton.setBackgroundColor(Color.rgb(148, 163, 184))
            }
        }
    }

    // ------------------------------------------------------------- действия

    private fun onAction() {
        if (status == DocumentDb.STATUS_NEW) {
            io.execute {
                db.startWork(uuid, terminalId())
                ui.post {
                    toast("Работа начата")
                    reload()
                }
            }
        } else if (status == DocumentDb.STATUS_WORK) {
            AlertDialog.Builder(this)
                .setTitle("Закончить сбор?")
                .setMessage("Документ станет «завершён». Досчитать можно будет только после повторного открытия в работе.")
                .setPositiveButton("Завершить") { _, _ ->
                    io.execute {
                        db.finishWork(uuid)
                        ui.post {
                            toast("Сбор завершён")
                            reload()
                        }
                    }
                }
                .setNegativeButton("Отмена", null)
                .show()
        }
    }

    private fun onUndo() {
        io.execute {
            val ok = db.undoLastScan(uuid)
            ui.post {
                if (ok) lastScan.text = "Скан отменён" else toast("Отменять нечего")
                reload()
            }
        }
    }

    // ----------------------------------------------------------------- скан

    private fun onScanIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action != ACTION_DECODE) return
        var text = intent.getStringExtra(EXTRA_STRING)
        if (text.isNullOrEmpty()) {
            val raw = intent.getByteArrayExtra(EXTRA_BYTES)
            val length = intent.getIntExtra(EXTRA_LENGTH, 0)
            if (raw != null && raw.isNotEmpty()) {
                val n = if (length in 1..raw.size) length else raw.size
                text = String(raw, 0, n, Charsets.UTF_8)
            }
        }
        val barcode = text?.trim().orEmpty()
        if (barcode.isEmpty()) return
        Log.i(TAG, "scan intent: barcode=$barcode action=${intent.action}")

        io.execute {
            val outcome = try {
                db.scan(uuid, barcode)
            } catch (e: Exception) {
                ui.post { toast("Ошибка записи скана: ${e.message}") }
                return@execute
            }
            Log.i(TAG, "scan result: matched=${outcome.matched} line=${outcome.line} fact=${outcome.fact}")
            ui.post {
                if (outcome.matched) {
                    lastScan.text = "$barcode\n${outcome.code} · ${num(outcome.fact ?: 0.0)} ${outcome.unit}"
                    reload()
                } else {
                    lastScan.text = "$barcode\nштрихкод не найден в документе"
                    toast("Штрихкод $barcode не найден в документе")
                }
            }
        }
    }

    // -------------------------------------------------------------- прочее

    private fun terminalId(): String {
        val androidId = try {
            Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        } catch (e: Exception) {
            ""
        }
        return Build.MODEL + "-" + androidId.take(8)
    }

    private fun num(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format("%.3f", value).trimEnd('0').trimEnd('.')

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun dp(value: Int): Int = Math.round(value * resources.displayMetrics.density)

    private fun rowParams() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { leftMargin = dp(12); rightMargin = dp(12) }

    private inner class ItemAdapter(var items: List<DocItem>) : BaseAdapter() {
        override fun getCount(): Int = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val item = items[position]
            val row = LinearLayout(this@DocumentActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(6), dp(12), dp(6))
            }
            val fact = item.qtyFact
            val counted = fact != null
            val mismatch = counted && fact != item.qtyAccount

            row.addView(TextView(this@DocumentActivity).apply {
                text = "${item.code} · ${item.name}"
                textSize = 12f
                setTextColor(if (counted) Color.rgb(15, 23, 42) else Color.rgb(71, 85, 105))
                setTypeface(if (counted) Typeface.DEFAULT_BOLD else Typeface.DEFAULT)
            })
            row.addView(TextView(this@DocumentActivity).apply {
                val factText = if (fact == null) "—" else num(fact)
                text = "учёт ${num(item.qtyAccount)} ${item.unit}   ·   факт $factText" +
                    if (mismatch) "   ·   расхождение" else ""
                textSize = 11f
                setTextColor(
                    when {
                        mismatch -> Color.rgb(217, 119, 6)
                        counted -> Color.rgb(22, 163, 74)
                        else -> Color.rgb(148, 163, 184)
                    }
                )
            })
            return row
        }
    }

    companion object {
        private const val TAG = "POSTerminal"

        const val EXTRA_UUID = "uuid"

        private const val ACTION_DECODE = "android.intent.ACTION_DECODE_DATA"
        private const val EXTRA_STRING = "barcode_string"
        private const val EXTRA_BYTES = "barcode"
        private const val EXTRA_LENGTH = "length"
    }
}
