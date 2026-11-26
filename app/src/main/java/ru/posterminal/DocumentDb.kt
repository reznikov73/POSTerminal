package ru.posterminal

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

/**
 * Хранилище документов на SQLite (платформенный, без внешних зависимостей).
 *
 * Схема:
 * - `documents` — шапка, признаки работы и счётчики прогресса;
 * - `items` — табличная часть, `qty_fact = NULL` значит «не считали»;
 * - `barcodes` — все штрихкоды документа с индексом по коду (поиск при скане);
 * - `scan_log` — журнал сканов для отмены последнего.
 *
 * Все методы, меняющие данные, оборачиваются в транзакцию: один скан либо учтён
 * целиком, либо не учтён вовсе.
 */
class DocumentDb(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    companion object {
        const val STATUS_NEW = 0
        const val STATUS_WORK = 1
        const val STATUS_DONE = 2

        private const val DB_NAME = "posterminal.db"
        private const val DB_VERSION = 1

        private fun nowIso(): String =
            OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX"))
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE documents (
              uuid             TEXT PRIMARY KEY,
              number           TEXT NOT NULL,
              date             TEXT NOT NULL,
              title            TEXT NOT NULL,
              warehouse_code   TEXT,
              warehouse_name   TEXT NOT NULL,
              status           INTEGER NOT NULL,
              terminal_id      TEXT,
              work_started     INTEGER NOT NULL DEFAULT 0,
              started_at       TEXT,
              collection_finished INTEGER NOT NULL DEFAULT 0,
              finished_at      TEXT,
              uploaded_to_1c   INTEGER NOT NULL DEFAULT 0,
              items_total      INTEGER NOT NULL,
              items_counted    INTEGER NOT NULL DEFAULT 0,
              schema_version   TEXT,
              imported_at      TEXT NOT NULL,
              updated_at       TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_doc_date ON documents(date)")
        db.execSQL("CREATE INDEX idx_doc_status ON documents(status, date)")
        db.execSQL(
            """
            CREATE TABLE items (
              uuid        TEXT NOT NULL REFERENCES documents(uuid) ON DELETE CASCADE,
              line        INTEGER NOT NULL,
              code        TEXT NOT NULL,
              name        TEXT NOT NULL,
              article     TEXT,
              unit        TEXT NOT NULL,
              qty_account REAL NOT NULL,
              qty_fact    REAL,
              PRIMARY KEY (uuid, line)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_item_code ON items(uuid, code)")
        db.execSQL(
            """
            CREATE TABLE barcodes (
              barcode TEXT NOT NULL PRIMARY KEY,
              uuid    TEXT NOT NULL,
              line    INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_barcode_item ON barcodes(uuid, line)")
        db.execSQL(
            """
            CREATE TABLE scan_log (
              id      INTEGER PRIMARY KEY AUTOINCREMENT,
              uuid    TEXT NOT NULL,
              line    INTEGER NOT NULL,
              barcode TEXT,
              delta   REAL NOT NULL,
              ts      TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_scan_uuid ON scan_log(uuid, id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Схема v1 — первая версия; миграции появятся вместе со сменой версии формата.
    }

    // ------------------------------------------------------------- импорт

    /**
     * Сохраняет документ из файла 1С.
     *
     * Повторный импорт того же `id` обновляет шапку и табличную часть, но
     * **сохраняет уже введённый факт** (по коду номенклатуры) и признаки работы.
     *
     * @return true, если документ новый; false, если обновлён существующий
     */
    fun saveDocument(doc: Doc): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val exists = exists(db, doc.id)
            val oldFacts = if (exists) loadFacts(db, doc.id) else emptyMap()
            val now = nowIso()

            val header = ContentValues().apply {
                put("uuid", doc.id)
                put("number", doc.number)
                put("date", doc.date)
                put("title", doc.title)
                put("warehouse_code", doc.warehouseCode)
                put("warehouse_name", doc.warehouseName)
                put("items_total", doc.items.size)
                put("schema_version", doc.schema)
                put("imported_at", now)
                put("updated_at", now)
                if (!exists) {
                    put("status", STATUS_NEW)
                    put("work_started", 0)
                    put("collection_finished", 0)
                    put("uploaded_to_1c", 0)
                    put("items_counted", 0)
                }
            }
            if (exists) {
                db.update("documents", header, "uuid = ?", arrayOf(doc.id))
            } else {
                db.insertOrThrow("documents", null, header)
            }

            db.delete("items", "uuid = ?", arrayOf(doc.id))
            db.delete("barcodes", "uuid = ?", arrayOf(doc.id))

            for (item in doc.items) {
                val iv = ContentValues().apply {
                    put("uuid", doc.id)
                    put("line", item.line)
                    put("code", item.code)
                    put("name", item.name)
                    put("article", item.article)
                    put("unit", item.unit)
                    put("qty_account", item.qtyAccount)
                    val fact = oldFacts[item.code]
                    if (fact == null) putNull("qty_fact") else put("qty_fact", fact)
                }
                db.insertOrThrow("items", null, iv)
                for (bc in item.barcodes) {
                    val bv = ContentValues().apply {
                        put("barcode", bc)
                        put("uuid", doc.id)
                        put("line", item.line)
                    }
                    db.insertWithOnConflict("barcodes", null, bv, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }

            recount(db, doc.id)
            db.setTransactionSuccessful()
            return !exists
        } finally {
            db.endTransaction()
        }
    }

    // -------------------------------------------------------------- журнал

    /**
     * Список документов под фильтр и сортировку журнала.
     *
     * Поиск идёт по номеру, названию, складу, а также по табличной части:
     * наименование, артикул, код и штрихкоды.
     *
     * @param filter условия отбора; пустые поля означают «без ограничения»
     * @return шапки документов в нужном порядке
     */
    fun list(filter: DocFilter): List<DocHeader> {
        val where = StringBuilder("1 = 1")
        val args = ArrayList<String>()

        filter.dateFrom?.let { where.append(" AND date >= ?"); args.add(it) }
        filter.dateTo?.let { where.append(" AND date <= ?"); args.add(it) }

        if (filter.statuses.isNotEmpty()) {
            val statusList = filter.statuses.sorted()
            where.append(" AND status IN (")
                .append(statusList.joinToString(",") { "?" })
                .append(")")
            statusList.forEach { args.add(it.toString()) }
        }

        val q = filter.query?.trim().orEmpty()
        if (q.isNotEmpty()) {
            val like = "%" + q.replace("%", "").replace("_", "") + "%"
            where.append(
                " AND (number LIKE ? OR title LIKE ? OR warehouse_name LIKE ?" +
                    " OR EXISTS (SELECT 1 FROM items i WHERE i.uuid = documents.uuid" +
                    "            AND (i.name LIKE ? OR i.article LIKE ? OR i.code LIKE ?))" +
                    " OR EXISTS (SELECT 1 FROM barcodes b WHERE b.uuid = documents.uuid AND b.barcode LIKE ?))"
            )
            repeat(7) { args.add(like) }
        }

        val sql = "SELECT uuid, number, date, title, warehouse_name, status, items_total, items_counted," +
            " work_started, collection_finished, uploaded_to_1c FROM documents" +
            " WHERE $where ORDER BY ${filter.sort.sql}"

        val result = ArrayList<DocHeader>()
        readableDatabase.rawQuery(sql, args.toTypedArray()).use { c ->
            while (c.moveToNext()) {
                result.add(
                    DocHeader(
                        uuid = c.getString(0),
                        number = c.getString(1),
                        date = c.getString(2),
                        title = c.getString(3),
                        warehouse = c.getString(4),
                        status = c.getInt(5),
                        itemsTotal = c.getInt(6),
                        itemsCounted = c.getInt(7),
                        workStarted = c.getInt(8) == 1,
                        finished = c.getInt(9) == 1,
                        uploaded = c.getInt(10) == 1
                    )
                )
            }
        }
        return result
    }

    /** Загружает документ целиком (шапка + строки) или null, если его нет. */
    fun load(id: String): Doc? {
        var doc: Doc? = null
        readableDatabase.rawQuery(
            "SELECT number, date, title, warehouse_code, warehouse_name, schema_version FROM documents WHERE uuid = ?",
            arrayOf(id)
        ).use { c ->
            if (c.moveToNext()) {
                doc = Doc(
                    id = id,
                    schema = c.getString(5) ?: "posterminal.inventory/1",
                    number = c.getString(0),
                    date = c.getString(1),
                    title = c.getString(2),
                    warehouseCode = c.getString(3) ?: "",
                    warehouseName = c.getString(4),
                    items = emptyList()
                )
            }
        }
        val base = doc ?: return null
        return base.copy(items = loadItemsString(id))
    }

    private fun loadItemsString(id: String): List<DocItem> {
        val items = ArrayList<DocItem>()
        readableDatabase.rawQuery(
            "SELECT line, code, name, article, unit, qty_account, qty_fact FROM items WHERE uuid = ? ORDER BY line",
            arrayOf(id)
        ).use { c ->
            while (c.moveToNext()) {
                val barcodes = ArrayList<String>()
                readableDatabase.rawQuery(
                    "SELECT barcode FROM barcodes WHERE uuid = ? AND line = ? ORDER BY barcode",
                    arrayOf(id, c.getInt(0).toString())
                ).use { b ->
                    while (b.moveToNext()) barcodes.add(b.getString(0))
                }
                items.add(
                    DocItem(
                        line = c.getInt(0),
                        code = c.getString(1),
                        name = c.getString(2),
                        article = c.getString(3) ?: "",
                        unit = c.getString(4),
                        qtyAccount = c.getDouble(5),
                        qtyFact = if (c.isNull(6)) null else c.getDouble(6),
                        barcodes = barcodes
                    )
                )
            }
        }
        return items
    }

    /** Шапка одного документа (для формы) или null. */
    fun header(id: String): DocHeader? {
        readableDatabase.rawQuery(
            "SELECT uuid, number, date, title, warehouse_name, status, items_total, items_counted," +
                " work_started, collection_finished, uploaded_to_1c FROM documents WHERE uuid = ?",
            arrayOf(id)
        ).use { c ->
            if (c.moveToNext()) {
                return DocHeader(
                    uuid = c.getString(0),
                    number = c.getString(1),
                    date = c.getString(2),
                    title = c.getString(3),
                    warehouse = c.getString(4),
                    status = c.getInt(5),
                    itemsTotal = c.getInt(6),
                    itemsCounted = c.getInt(7),
                    workStarted = c.getInt(8) == 1,
                    finished = c.getInt(9) == 1,
                    uploaded = c.getInt(10) == 1
                )
            }
        }
        return null
    }

    /** Прогресс документа: (просчитано позиций, всего позиций). */
    fun progress(id: String): Pair<Int, Int> {
        readableDatabase.rawQuery(
            "SELECT items_total, items_counted FROM documents WHERE uuid = ?", arrayOf(id)
        ).use { c ->
            if (c.moveToNext()) return Pair(c.getInt(0), c.getInt(1))
        }
        return Pair(0, 0)
    }

    // ----------------------------------------------------------------- скан

    /**
     * Учитывает скан: находит строку по штрихкоду и увеличивает факт на 1.
     *
     * @param id документ
     * @param barcode код, пришедший от сканера
     * @return результат: найдена ли строка и какое значение факта получилось
     */
    fun scan(id: String, barcode: String): ScanOutcome {
        val db = writableDatabase
        db.beginTransaction()
        try {
            var line = -1
            db.rawQuery(
                "SELECT line FROM barcodes WHERE barcode = ? AND uuid = ?", arrayOf(barcode, id)
            ).use { c -> if (c.moveToNext()) line = c.getInt(0) }
            if (line < 0) return ScanOutcome(false, 0, "", "", "", null)

            var code = ""
            var name = ""
            var unit = "шт"
            var fact = 0.0
            db.rawQuery(
                "SELECT code, name, unit, qty_fact FROM items WHERE uuid = ? AND line = ?",
                arrayOf(id, line.toString())
            ).use { c ->
                if (!c.moveToNext()) return ScanOutcome(false, 0, "", "", "", null)
                code = c.getString(0)
                name = c.getString(1)
                unit = c.getString(2)
                fact = (if (c.isNull(3)) 0.0 else c.getDouble(3)) + 1.0
            }

            db.execSQL(
                "UPDATE items SET qty_fact = ? WHERE uuid = ? AND line = ?",
                arrayOf<Any?>(fact, id, line)
            )
            db.execSQL(
                "INSERT INTO scan_log(uuid, line, barcode, delta, ts) VALUES(?, ?, ?, ?, ?)",
                arrayOf<Any?>(id, line, barcode, 1.0, nowIso())
            )
            recount(db, id)
            db.setTransactionSuccessful()
            return ScanOutcome(true, line, code, name, unit, fact)
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Отменяет последний скан документа.
     *
     * @return true, если было что отменять
     */
    fun undoLastScan(id: String): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            var logId = -1L
            var line = -1
            var delta = 1.0
            db.rawQuery(
                "SELECT id, line, delta FROM scan_log WHERE uuid = ? ORDER BY id DESC LIMIT 1",
                arrayOf(id)
            ).use { c ->
                if (c.moveToNext()) {
                    logId = c.getLong(0)
                    line = c.getInt(1)
                    delta = c.getDouble(2)
                }
            }
            if (logId < 0) return false

            db.delete("scan_log", "id = ?", arrayOf(logId.toString()))
            db.execSQL(
                "UPDATE items SET qty_fact = CASE WHEN qty_fact - ? <= 0 THEN NULL ELSE qty_fact - ? END" +
                    " WHERE uuid = ? AND line = ?",
                arrayOf<Any?>(delta, delta, id, line)
            )
            recount(db, id)
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    /** Состояние документа для выгрузки: признаки и отметки времени. */
    fun state(id: String): DocState? {
        readableDatabase.rawQuery(
            "SELECT work_started, started_at, collection_finished, finished_at, terminal_id, uploaded_to_1c" +
                " FROM documents WHERE uuid = ?",
            arrayOf(id)
        ).use { c ->
            if (c.moveToNext()) {
                return DocState(
                    workStarted = c.getInt(0) == 1,
                    startedAt = if (c.isNull(1)) null else c.getString(1),
                    collectionFinished = c.getInt(2) == 1,
                    finishedAt = if (c.isNull(3)) null else c.getString(3),
                    terminalId = if (c.isNull(4)) null else c.getString(4),
                    uploaded = c.getInt(5) == 1
                )
            }
        }
        return null
    }

    /** Документы, у которых есть посчитанный факт и которые ещё не отправлены в 1С. */
    fun pendingUpload(): List<String> {
        val out = ArrayList<String>()
        readableDatabase.rawQuery(
            "SELECT uuid FROM documents WHERE uploaded_to_1c = 0" +
                " AND EXISTS (SELECT 1 FROM items i WHERE i.uuid = documents.uuid AND i.qty_fact IS NOT NULL)",
            null
        ).use { c -> while (c.moveToNext()) out.add(c.getString(0)) }
        return out
    }

    /** Отмечает документ как выгруженный в 1С. */
    fun markUploaded(id: String) {
        writableDatabase.execSQL(
            "UPDATE documents SET uploaded_to_1c = 1, updated_at = ? WHERE uuid = ?",
            arrayOf<Any?>(nowIso(), id)
        )
    }
    // -------------------------------------------------------------- признаки

    /** Ставит признак начала работы и запоминает терминал и время. */
    fun startWork(id: String, terminalId: String) {
        val now = nowIso()
        writableDatabase.execSQL(
            "UPDATE documents SET work_started = 1, started_at = ?, terminal_id = ?, status = ?, updated_at = ?" +
                " WHERE uuid = ? AND status = ?",
            arrayOf<Any?>(now, terminalId, STATUS_WORK, now, id, STATUS_NEW)
        )
    }

    /** Ставит признак окончания сбора данных. */
    fun finishWork(id: String) {
        val now = nowIso()
        writableDatabase.execSQL(
            "UPDATE documents SET collection_finished = 1, finished_at = ?, status = ?, updated_at = ?" +
                " WHERE uuid = ? AND status <> ?",
            arrayOf<Any?>(now, STATUS_DONE, now, id, STATUS_DONE)
        )
    }

    /** Удаляет документ вместе со строками, штрихкодами и журналом сканов. */
    fun delete(id: String) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("scan_log", "uuid = ?", arrayOf(id))
            db.delete("documents", "uuid = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // -------------------------------------------------------------- служебное

    private fun exists(db: SQLiteDatabase, id: String): Boolean {
        db.rawQuery("SELECT 1 FROM documents WHERE uuid = ?", arrayOf(id)).use { c ->
            return c.moveToNext()
        }
    }

    private fun loadFacts(db: SQLiteDatabase, id: String): Map<String, Double> {
        val facts = HashMap<String, Double>()
        db.rawQuery(
            "SELECT code, qty_fact FROM items WHERE uuid = ? AND qty_fact IS NOT NULL", arrayOf(id)
        ).use { c ->
            while (c.moveToNext()) facts[c.getString(0)] = c.getDouble(1)
        }
        return facts
    }

    private fun recount(db: SQLiteDatabase, id: String) {
        db.execSQL(
            "UPDATE documents SET items_counted = (SELECT COUNT(*) FROM items WHERE uuid = ? AND qty_fact IS NOT NULL)," +
                " updated_at = ? WHERE uuid = ?",
            arrayOf<Any?>(id, nowIso(), id)
        )
    }
}
