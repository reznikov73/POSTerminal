package ru.posterminal

import org.json.JSONArray
import org.json.JSONObject

/** Состояние документа из БД, нужное для выгрузки в 1С. */
data class DocState(
    val workStarted: Boolean,
    val startedAt: String?,
    val collectionFinished: Boolean,
    val finishedAt: String?,
    val terminalId: String?,
    val uploaded: Boolean
)

/**
 * Собирает JSON накладной для возврата в 1С: та же структура, что пришла,
 * плюс фактическое количество и признаки работы.
 */
object DocumentWriter {

    /**
     * @param doc документ с табличной частью (факты берутся из [DocItem.qtyFact])
     * @param state признаки работы и терминала
     * @return JSON в формате `posterminal.inventory/1`
     */
    fun toJson(doc: Doc, state: DocState): String {
        val root = JSONObject()
        root.put("schema", "posterminal.inventory/1")
        root.put("id", doc.id)
        root.put("number", doc.number)
        root.put("date", doc.date)
        root.put("title", doc.title)

        val warehouse = JSONObject()
        warehouse.put("code", doc.warehouseCode)
        warehouse.put("name", doc.warehouseName)
        root.put("warehouse", warehouse)

        root.put("terminalId", state.terminalId ?: JSONObject.NULL)
        root.put("workStarted", state.workStarted)
        root.put("startedAt", state.startedAt ?: JSONObject.NULL)
        root.put("collectionFinished", state.collectionFinished)
        root.put("finishedAt", state.finishedAt ?: JSONObject.NULL)
        root.put("uploadedTo1C", state.uploaded)

        val items = JSONArray()
        for (item in doc.items) {
            val o = JSONObject()
            o.put("line", item.line)
            o.put("code", item.code)
            o.put("name", item.name)
            o.put("article", item.article)
            o.put("unit", item.unit)
            o.put("qtyAccount", item.qtyAccount)
            if (item.qtyFact == null) o.put("qtyFact", JSONObject.NULL) else o.put("qtyFact", item.qtyFact)
            val barcodes = JSONArray()
            for (bc in item.barcodes) barcodes.put(bc)
            o.put("barcodes", barcodes)
            items.put(o)
        }
        root.put("items", items)
        return root.toString(2)
    }
}
