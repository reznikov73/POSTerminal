package ru.posterminal

import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

/** Ошибка разбора файла накладной — показывается пользователю как есть. */
class ParseException(message: String) : Exception(message)

/**
 * Разбор файла накладной из 1С: JSON (основной) или XML (зеркальный формат).
 *
 * Оба формата описывают одну структуру, поэтому разбор сходится в общий [Doc]
 * и проходит одну и ту же проверку (см. [validate]).
 */
object DocumentParser {

    /**
     * Разбирает документ, определяя формат по первому значимому символу.
     *
     * @param text содержимое файла целиком
     * @return документ с шапкой и табличной частью
     * @throws ParseException если формат не распознан или данные не проходят проверку
     */
    fun parse(text: String): Doc {
        val body = text.removePrefix("\uFEFF").trimStart()
        if (body.isEmpty()) throw ParseException("Файл пуст")
        val doc = when {
            body.startsWith("{") -> parseJson(body)
            body.startsWith("<") -> parseXml(body)
            else -> throw ParseException("Неизвестный формат: ожидается JSON или XML")
        }
        return validate(doc)
    }

    // ------------------------------------------------------------------ JSON

    private fun parseJson(text: String): Doc {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw ParseException("JSON не разобран: ${e.message}")
        }
        val itemsJson = root.optJSONArray("items")
            ?: throw ParseException("Нет табличной части items")

        val items = ArrayList<DocItem>(itemsJson.length())
        for (i in 0 until itemsJson.length()) {
            val o = itemsJson.optJSONObject(i) ?: continue
            val barcodes = ArrayList<String>()
            val bc = o.optJSONArray("barcodes")
            if (bc != null) {
                for (b in 0 until bc.length()) {
                    val s = bc.optString(b).trim()
                    if (s.isNotEmpty()) barcodes.add(s)
                }
            }
            items.add(
                DocItem(
                    line = if (o.has("line")) o.optInt("line", i + 1) else i + 1,
                    code = o.optString("code").trim(),
                    name = o.optString("name").trim(),
                    article = o.optString("article").trim(),
                    unit = o.optString("unit", "шт").trim(),
                    qtyAccount = o.optDouble("qtyAccount", 0.0),
                    qtyFact = if (o.isNull("qtyFact")) null else o.optDouble("qtyFact", 0.0),
                    barcodes = barcodes
                )
            )
        }

        val warehouse = root.optJSONObject("warehouse")
        return Doc(
            id = root.optString("id").trim(),
            schema = root.optString("schema", "posterminal.inventory/1"),
            number = root.optString("number").trim(),
            date = root.optString("date").trim(),
            title = root.optString("title").trim(),
            warehouseCode = warehouse?.optString("code")?.trim().orEmpty(),
            warehouseName = warehouse?.optString("name")?.trim().orEmpty(),
            items = items
        )
    }

    // ------------------------------------------------------------------- XML

    private class ItemDraft {
        var line = 0
        var code = ""
        var name = ""
        var article = ""
        var unit = "шт"
        var qtyAccount = 0.0
        var qtyFact: Double? = null
        val barcodes = ArrayList<String>()

        fun build(index: Int) = DocItem(
            line = if (line > 0) line else index + 1,
            code = code, name = name, article = article, unit = unit,
            qtyAccount = qtyAccount, qtyFact = qtyFact, barcodes = barcodes
        )
    }

    private fun parseXml(text: String): Doc {
        val parser = try {
            XmlPullParserFactory.newInstance().newPullParser().apply { setInput(StringReader(text)) }
        } catch (e: Exception) {
            throw ParseException("XML не разобран: ${e.message}")
        }

        var id = ""
        var schema = "posterminal.inventory/1"
        var number = ""
        var date = ""
        var title = ""
        var whCode = ""
        var whName = ""
        val items = ArrayList<DocItem>()
        var current: ItemDraft? = null
        var inBarcodes = false
        var element = ""
        var index = 0

        try {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        element = parser.name ?: ""
                        when (element) {
                            "inventory" -> {
                                id = parser.getAttributeValue(null, "id")?.trim().orEmpty()
                                schema = parser.getAttributeValue(null, "schema") ?: schema
                            }
                            "warehouse" -> whCode = parser.getAttributeValue(null, "code")?.trim().orEmpty()
                            "item" -> current = ItemDraft()
                            "barcodes" -> inBarcodes = true
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val t = (parser.text ?: "").trim()
                        val draft = current
                        if (t.isNotEmpty()) {
                            if (inBarcodes && element == "barcode" && draft != null) {
                                draft.barcodes.add(t)
                            } else if (draft != null && element !in ROOT_ONLY) {
                                when (element) {
                                    "line" -> draft.line = t.toIntOrNull() ?: 0
                                    "code" -> draft.code = t
                                    "name" -> draft.name = t
                                    "article" -> draft.article = t
                                    "unit" -> draft.unit = t
                                    "qtyAccount" -> draft.qtyAccount = t.replace(',', '.').toDoubleOrNull() ?: 0.0
                                    "qtyFact" -> draft.qtyFact = t.replace(',', '.').toDoubleOrNull()
                                }
                            } else {
                                when (element) {
                                    "number" -> number = t
                                    "date" -> date = t
                                    "title" -> title = t
                                    "warehouse" -> whName = t
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (parser.name) {
                            "barcodes" -> inBarcodes = false
                            "item" -> {
                                current?.let { items.add(it.build(index)) }
                                index++
                                current = null
                            }
                        }
                    }
                }
                event = parser.next()
            }
        } catch (e: ParseException) {
            throw e
        } catch (e: Exception) {
            throw ParseException("XML не разобран: ${e.message}")
        }

        return Doc(
            id = id, schema = schema, number = number, date = date, title = title,
            warehouseCode = whCode, warehouseName = whName, items = items
        )
    }

    // -------------------------------------------------------------- проверка

    /**
     * Проверяет обязательные поля и уникальность кодов и штрихкодов.
     *
     * @return тот же документ, если проверка прошла
     * @throws ParseException с понятным текстом при нарушении контракта
     */
    private fun validate(doc: Doc): Doc {
        if (doc.id.isBlank()) throw ParseException("Нет идентификатора документа (id)")
        if (doc.number.isBlank()) throw ParseException("Нет номера документа")
        if (doc.date.isBlank()) throw ParseException("Нет даты документа")
        if (doc.warehouseName.isBlank()) throw ParseException("Нет склада")
        if (doc.items.isEmpty()) throw ParseException("Табличная часть пуста")

        val codes = HashSet<String>(doc.items.size)
        val barcodes = HashSet<String>()
        for (item in doc.items) {
            if (item.code.isBlank()) throw ParseException("Строка ${item.line}: пустой код")
            if (!codes.add(item.code)) throw ParseException("Код ${item.code} встречается дважды")
            if (item.unit != "шт" && item.unit != "г") {
                throw ParseException("Строка ${item.line}: единица «${item.unit}» не поддерживается")
            }
            for (bc in item.barcodes) {
                if (!barcodes.add(bc)) throw ParseException("Штрихкод $bc встречается дважды")
            }
        }
        return doc
    }

    private val ROOT_ONLY = setOf("number", "date", "title", "warehouse", "terminalId",
        "workStarted", "startedAt", "collectionFinished", "uploadedTo1C")
}
