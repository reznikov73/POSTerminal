package ru.posterminal

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.time.LocalDate
import java.util.concurrent.Executors

/**
 * Журнал документов: список накладных с поиском, фильтрами и сортировкой.
 *
 * Экран стартовый: отсюда документы загружаются из файлов 1С (через системный
 * выбор файла или из папки обмена), здесь же открывается карточка документа.
 */
class MainActivity : Activity() {

    private lateinit var db: DocumentDb
    private lateinit var list: ListView
    private lateinit var footer: TextView
    private lateinit var empty: TextView
    private lateinit var search: EditText
    private lateinit var adapter: DocAdapter
    private lateinit var statusChips: MutableList<TextView>
    private lateinit var periodChips: MutableList<TextView>

    private val io = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())

    private var query: String? = null
    private var dateFrom: String? = null
    private var dateTo: String? = null
    private var statuses: Set<Int> = emptySet()
    private var sort: DocSort = DocSort.DATE_DESC

    private val reloadTask = Runnable { reload() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = DocumentDb(this)
        adapter = DocAdapter(ArrayList())
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        reload()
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

        // заголовок + кнопки импорта
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(8), dp(6))
        }
        titleRow.addView(TextView(this).apply {
            text = "Документы"
            textSize = 19f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.rgb(15, 23, 42))
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        titleRow.addView(smallButton("Файл") { pickFiles() })
        titleRow.addView(smallButton("Обмен") { startActivity(Intent(this@MainActivity, SyncActivity::class.java)) })
        titleRow.addView(smallButton("Папка") { importInbox() })
        root.addView(titleRow)

        // поиск
        search = EditText(this).apply {
            hint = "Поиск: номер, склад, товар, штрихкод"
            textSize = 13f
            setSingleLine()
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setBackgroundColor(Color.WHITE)
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString()
                ui.removeCallbacks(reloadTask)
                ui.postDelayed(reloadTask, 250)
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        root.addView(search, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = dp(12)
            rightMargin = dp(12)
        })

        // статусы
        statusChips = ArrayList()
        root.addView(chipRow(statusChips, listOf("Все", "Новые", "В работе", "Готово")) { index ->
            statuses = when (index) {
                0 -> emptySet()
                1 -> setOf(DocumentDb.STATUS_NEW)
                2 -> setOf(DocumentDb.STATUS_WORK)
                else -> setOf(DocumentDb.STATUS_DONE)
            }
            reload()
        }, rowParams())

        // период
        periodChips = ArrayList()
        root.addView(chipRow(periodChips, listOf("Всё", "Сегодня", "7 дней", "30 дней")) { index ->
            val today = LocalDate.now()
            when (index) {
                0 -> { dateFrom = null; dateTo = null }
                1 -> { dateFrom = today.toString(); dateTo = today.toString() }
                2 -> { dateFrom = today.minusDays(6).toString(); dateTo = today.toString() }
                else -> { dateFrom = today.minusDays(29).toString(); dateTo = today.toString() }
            }
            reload()
        }, rowParams())

        // сортировка
        val sortRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(2), dp(12), dp(6))
        }
        sortRow.addView(TextView(this).apply {
            text = "Сортировка:"
            textSize = 12f
            setTextColor(Color.rgb(100, 116, 139))
        })
        val sortSpinner = Spinner(this)
        val sortLabels = arrayOf("Дата ↓", "Дата ↑", "Номер", "Склад", "Прогресс")
        sortSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sortLabels.toList()).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        sortSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                sort = when (position) {
                    1 -> DocSort.DATE_ASC
                    2 -> DocSort.NUMBER_ASC
                    3 -> DocSort.WAREHOUSE_ASC
                    4 -> DocSort.PROGRESS_DESC
                    else -> DocSort.DATE_DESC
                }
                reload()
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
        sortRow.addView(sortSpinner, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(sortRow)

        // список
        list = ListView(this).apply {
            divider = null
            dividerHeight = 0
            setPadding(dp(12), 0, dp(12), 0)
            clipToPadding = false
        }
        empty = TextView(this).apply {
            text = "Документов нет.\nЗагрузите файл из 1С: «Файл» или «Папка»."
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(148, 163, 184))
            visibility = View.GONE
        }
        val listWrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        listWrap.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        listWrap.addView(empty, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(listWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        footer = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.rgb(100, 116, 139))
            setPadding(dp(12), dp(4), dp(12), dp(6))
        }
        root.addView(footer)

        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ -> open(adapter.items[position]) }
        list.setOnItemLongClickListener { _, _, position, _ ->
            confirmDelete(adapter.items[position]); true
        }
        setContentView(root)
    }

    private fun smallButton(text: String, onClick: () -> Unit): Button =
        Button(this, null, 0).apply {
            this.text = text
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(37, 99, 235))
            setPadding(dp(10), dp(6), dp(10), dp(6))
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { onClick() }
        }

    private fun chipRow(target: MutableList<TextView>, labels: List<String>, onPick: (Int) -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(2), dp(12), dp(2))
        }
        val chips = ArrayList<TextView>()
        for (i in labels.indices) {
            val chip = TextView(this).apply {
                text = labels[i]
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(4), dp(8), dp(4))
                setOnClickListener {
                    target.forEachIndexed { idx, v -> paintChip(v, idx == i) }
                    onPick(i)
                }
            }
            paintChip(chip, i == 0)
            chips.add(chip)
            row.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(6)
            })
        }
        target.clear()
        target.addAll(chips)
        return row
    }

    private fun paintChip(chip: TextView, selected: Boolean) {
        chip.setTextColor(if (selected) Color.WHITE else Color.rgb(71, 85, 105))
        chip.setBackgroundColor(if (selected) Color.rgb(37, 99, 235) else Color.WHITE)
    }

    // -------------------------------------------------------------- данные

    private fun reload() {
        val filter = DocFilter(query, dateFrom, dateTo, statuses, sort)
        io.execute {
            val rows = try {
                db.list(filter)
            } catch (e: Exception) {
                ui.post { toast("Ошибка чтения списка: ${e.message}") }
                emptyList()
            }
            ui.post {
                adapter.items = rows
                adapter.notifyDataSetChanged()
                list.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
                empty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
                footer.text = "Документов: ${rows.size}"
            }
        }
    }

    private fun open(header: DocHeader) {
        startActivity(Intent(this, DocumentActivity::class.java).putExtra(DocumentActivity.EXTRA_UUID, header.uuid))
    }

    // -------------------------------------------------------------- импорт

    private fun pickFiles() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(intent, REQ_OPEN)
    }

    private fun importInbox() {
        val dir = inboxDir()
        val files = dir.listFiles { f -> f.isFile && (f.name.endsWith(".json") || f.name.endsWith(".xml")) }
            ?.toList().orEmpty()
        if (files.isEmpty()) {
            toast("В папке пусто: ${dir.absolutePath}")
            return
        }
        io.execute {
            val text = StringBuilder()
            var ok = 0
            for (f in files) {
                try {
                    val doc = DocumentParser.parse(f.readText(Charsets.UTF_8))
                    val fresh = db.saveDocument(doc)
                    ok++
                    text.append(if (fresh) "+ " else "~ ").append(f.name).append('\n')
                } catch (e: Exception) {
                    text.append("! ").append(f.name).append(": ").append(e.message).append('\n')
                }
            }
            ui.post {
                toast("Импортировано: $ok из ${files.size}")
                showReport("Импорт из папки", text.toString())
                reload()
            }
        }
    }

    private fun importUris(uris: List<Uri>) {
        io.execute {
            val text = StringBuilder()
            var ok = 0
            for (uri in uris) {
                try {
                    val raw = contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                        ?: throw IllegalStateException("не удалось открыть файл")
                    val doc = DocumentParser.parse(raw)
                    val fresh = db.saveDocument(doc)
                    ok++
                    text.append(if (fresh) "+ " else "~ ").append(doc.number).append('\n')
                } catch (e: Exception) {
                    text.append("! ").append(uri.lastPathSegment).append(": ").append(e.message).append('\n')
                }
            }
            ui.post {
                toast("Импортировано: $ok из ${uris.size}")
                showReport("Импорт файлов", text.toString())
                reload()
            }
        }
    }

    @Deprecated("startActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_OPEN || resultCode != RESULT_OK || data == null) return
        val uris = ArrayList<Uri>()
        val clip = data.clipData
        if (clip != null) {
            for (i in 0 until clip.itemCount) uris.add(clip.getItemAt(i).uri)
        } else {
            data.data?.let { uris.add(it) }
        }
        if (uris.isNotEmpty()) importUris(uris)
    }

    private fun confirmDelete(header: DocHeader) {
        AlertDialog.Builder(this)
            .setTitle("Удалить документ?")
            .setMessage("${header.number} от ${header.date}\n${header.warehouse}\n\nПосчитанное будет потеряно.")
            .setPositiveButton("Удалить") { _, _ ->
                io.execute {
                    db.delete(header.uuid)
                    ui.post { reload() }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showReport(title: String, body: String) {
        AlertDialog.Builder(this).setTitle(title).setMessage(body).setPositiveButton("OK", null).show()
    }

    private fun inboxDir(): File {
        val dir = File(getExternalFilesDir(null) ?: filesDir, "inbox")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    // -------------------------------------------------------------- прочее

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private fun dp(value: Int): Int = Math.round(value * resources.displayMetrics.density)

    private fun rowParams() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun statusText(status: Int): String = when (status) {
        DocumentDb.STATUS_WORK -> "в работе"
        DocumentDb.STATUS_DONE -> "завершён"
        else -> "новый"
    }

    private fun statusColor(status: Int): Int = when (status) {
        DocumentDb.STATUS_WORK -> Color.rgb(217, 119, 6)
        DocumentDb.STATUS_DONE -> Color.rgb(22, 163, 74)
        else -> Color.rgb(71, 85, 105)
    }

    private fun num(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format("%.3f", value).trimEnd('0').trimEnd('.')

    private inner class DocAdapter(var items: List<DocHeader>) : BaseAdapter() {
        override fun getCount(): Int = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val h = items[position]
            val row = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setBackgroundColor(Color.WHITE)
            }

            val top = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            top.addView(TextView(this@MainActivity).apply {
                text = "${h.number}  ·  ${h.date}"
                textSize = 14f
                setTypeface(Typeface.DEFAULT_BOLD)
                setTextColor(Color.rgb(15, 23, 42))
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            top.addView(TextView(this@MainActivity).apply {
                text = statusText(h.status)
                textSize = 11f
                setTextColor(statusColor(h.status))
            })
            row.addView(top)

            row.addView(TextView(this@MainActivity).apply {
                text = "${h.warehouse}  ·  ${h.title}"
                textSize = 11f
                setTextColor(Color.rgb(100, 116, 139))
                setPadding(0, dp(2), 0, 0)
            })

            val progress = if (h.itemsTotal > 0) h.itemsCounted * 100 / h.itemsTotal else 0
            row.addView(TextView(this@MainActivity).apply {
                text = "Просчитано ${h.itemsCounted} из ${h.itemsTotal} ($progress%)" +
                    if (h.uploaded) "  ·  выгружен в 1С" else ""
                textSize = 11f
                setTextColor(if (h.status == DocumentDb.STATUS_DONE) Color.rgb(22, 163, 74) else Color.rgb(37, 99, 235))
                setPadding(0, dp(3), 0, 0)
            })

            val wrapper = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 0, 0, dp(6))
            }
            wrapper.addView(row)
            return wrapper
        }
    }

    companion object {
        private const val REQ_OPEN = 1001
    }
}
