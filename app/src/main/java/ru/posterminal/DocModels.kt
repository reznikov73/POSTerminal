package ru.posterminal

/**
 * Шапка документа для журнала.
 *
 * Отдельный лёгкий тип: журналу не нужна табличная часть, а тянуть её из БД
 * на каждый экран — лишние запросы и память.
 */
data class DocHeader(
    val uuid: String,
    val number: String,
    val date: String,
    val title: String,
    val warehouse: String,
    val status: Int,
    val itemsTotal: Int,
    val itemsCounted: Int,
    val workStarted: Boolean,
    val finished: Boolean,
    val uploaded: Boolean
)

/** Строка табличной части документа. */
data class DocItem(
    val line: Int,
    val code: String,
    val name: String,
    val article: String,
    val unit: String,
    val qtyAccount: Double,
    val qtyFact: Double?,
    val barcodes: List<String>
)

/** Разобранная накладная «Инвентаризация». */
data class Doc(
    val id: String,
    val schema: String,
    val number: String,
    val date: String,
    val title: String,
    val warehouseCode: String,
    val warehouseName: String,
    val items: List<DocItem>
)

/** Результат скана: нашли строку по штрихкоду или нет. */
data class ScanOutcome(
    val matched: Boolean,
    val line: Int,
    val code: String,
    val name: String,
    val unit: String,
    val fact: Double?
)

/** Фильтр журнала документов. */
data class DocFilter(
    val query: String? = null,
    val dateFrom: String? = null,
    val dateTo: String? = null,
    val statuses: Set<Int> = emptySet(),
    val sort: DocSort = DocSort.DATE_DESC
)

/** Порядок сортировки журнала. */
enum class DocSort(val sql: String) {
    DATE_DESC("date DESC, number DESC"),
    DATE_ASC("date ASC, number ASC"),
    NUMBER_ASC("number ASC"),
    WAREHOUSE_ASC("warehouse_name ASC, date DESC"),
    PROGRESS_DESC("(items_counted * 1.0 / (CASE WHEN items_total = 0 THEN 1 ELSE items_total END)) DESC, date DESC"
    )
}
