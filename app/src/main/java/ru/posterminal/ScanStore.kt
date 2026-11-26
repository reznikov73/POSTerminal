package ru.posterminal

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Накопитель отсканированных штрихкодов.
 *
 * Повторные сканы одного кода агрегируются в одну позицию с количеством.
 * Состояние сохраняется в файл после каждого скана — потеря при разряде
 * батареи или падении приложения не страшна.
 */
class ScanStore(context: Context) {

    /** Одна позиция: код + накопленное количество. */
    class Entry(
        val code: String,
        var qty: Int,
        var symbology: Int,
        var firstMs: Long,
        var lastMs: Long
    )

    private val ctx = context.applicationContext
    private val entries = LinkedHashMap<String, Entry>()
    /** Порядок сканов (для «Отменить последний»), ограничен по объёму. */
    private val history = ArrayList<String>()
    private var totalScans = 0

    init {
        load()
    }

    /**
     * Регистрирует скан кода.
     *
     * Новый код заводит позицию, повторный — увеличивает количество на 1 и обновляет
     * время последнего скана. Порядок сканов запоминается для [undoLast] (не глубже
     * 2000 записей) и сразу пишется на диск через [save].
     *
     * @param code распознанный штрихкод строкой; пустые строки отбрасывает вызывающий
     * @param symbology id символики из broadcast сканера (8 = EAN-13, 12 = EAN-8)
     * @param ms время скана, миллисекунды эпохи (System.currentTimeMillis)
     */
    @Synchronized
    fun add(code: String, symbology: Int, ms: Long) {
        val e = entries.getOrPut(code) { Entry(code, 0, symbology, ms, ms) }
        e.qty++
        e.symbology = symbology
        e.lastMs = ms
        totalScans++
        history.add(code)
        if (history.size > 2000) {
            history.subList(0, 1000).clear()
        }
        save()
    }

    /**
     * Отменяет последний скан.
     *
     * Уменьшает количество позиции на 1; позиция с нулевым остатком удаляется целиком.
     * Результат сразу сохраняется на диск.
     *
     * @return true — скан отменён; false — отменять нечего (история пуста или код уже удалён)
     */
    @Synchronized
    fun undoLast(): Boolean {
        if (history.isEmpty()) return false
        val code = history.removeAt(history.size - 1)
        val e = entries[code] ?: return false
        e.qty--
        totalScans--
        if (e.qty <= 0) {
            entries.remove(code)
        }
        save()
        return true
    }

    /**
     * Сбрасывает сессию: позиции, историю сканов и счётчик.
     *
     * Файл сессии перезаписывается пустым, поэтому после перезапуска приложения
     * список останется пустым.
     */
    @Synchronized
    fun clear() {
        entries.clear()
        history.clear()
        totalScans = 0
        save()
    }

    /**
     * Снимок позиций в порядке первого появления кода.
     *
     * Возвращается копия: по ней можно идти без блокировки хранилища, но изменения,
     * сделанные после вызова, в снимок уже не попадут.
     *
     * @return новый список [Entry]; пустой, если сканов ещё не было
     */
    @Synchronized
    fun snapshot(): List<Entry> = ArrayList(entries.values)

    /**
     * Сколько разных кодов накоплено в сессии.
     *
     * @return число позиций; повторные сканы одного кода его не увеличивают
     */
    @Synchronized
    fun uniqueCount(): Int = entries.size

    /**
     * Сколько всего сканов принято в сессии, включая повторы.
     *
     * @return счётчик сканов; уменьшается при отмене, обнуляется в [clear]
     */
    @Synchronized
    fun totalScans(): Int = totalScans

    /**
     * Собирает CSV для загрузки в 1С.
     *
     * Разделитель «;», кодировка UTF-8 с BOM — иначе 1С и Excel показывают
     * кириллицу кракозябрами. Строки идут в порядке первого появления кода,
     * время берётся из отметок скана, а не из текущих часов, поэтому сбитые часы
     * ТСД видны сразу в выгрузке.
     *
     * @return текст CSV с заголовком и переводами строк CRLF; заголовок есть
     *         даже у пустой сессии
     */
    @Synchronized
    fun buildCsv(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append("Штрихкод;Количество;Символика;Первый скан;Последний скан\r\n")
        for (e in entries.values) {
            sb.append(e.code).append(';')
                .append(e.qty).append(';')
                .append(symbologyName(e.symbology)).append(';')
                .append(fmt.format(Date(e.firstMs))).append(';')
                .append(fmt.format(Date(e.lastMs))).append("\r\n")
        }
        return sb.toString()
    }

    // ------------------------------------------------------------- сохранение

    /**
     * Пишет сессию в `session.tsv` во внутреннюю память приложения.
     *
     * Формат строки: `код\tколичество\tсимволика\tпервый мс\tпоследний мс`,
     * последняя строка — `#total\t<число сканов>`. Ошибки записи намеренно
     * игнорируются: накопление важнее сохранения, файл обновится на следующем скане.
     */
    private fun save() {
        try {
            val sb = StringBuilder()
            for (e in entries.values) {
                sb.append(e.code).append('\t')
                    .append(e.qty).append('\t')
                    .append(e.symbology).append('\t')
                    .append(e.firstMs).append('\t')
                    .append(e.lastMs).append('\n')
            }
            sb.append("#total\t").append(totalScans).append('\n')
            ctx.openFileOutput(FILE_NAME, Context.MODE_PRIVATE).use { fos ->
                fos.write(sb.toString().toByteArray(StandardCharsets.UTF_8))
            }
        } catch (_: Exception) {
            // накопление важнее сохранения: работаем дальше, файл обновится при следующем скане
        }
    }

    /**
     * Восстанавливает сессию из `session.tsv` при создании накопителя.
     *
     * Отсутствие файла и битые строки ошибкой не считаются: это первый запуск
     * или повреждённая запись — такие строки просто пропускаются.
     */
    private fun load() {
        try {
            ctx.openFileInput(FILE_NAME).use { fis ->
                BufferedReader(InputStreamReader(fis, StandardCharsets.UTF_8)).use { r ->
                    var line = r.readLine()
                    while (line != null) {
                        if (line.startsWith("#total\t")) {
                            totalScans = line.substring(7).toInt()
                        } else {
                            val p = line.split("\t")
                            if (p.size == 5) {
                                entries[p[0]] = Entry(
                                    p[0], p[1].toInt(), p[2].toInt(),
                                    p[3].toLong(), p[4].toLong()
                                )
                            }
                        }
                        line = r.readLine()
                    }
                }
            }
        } catch (_: Exception) {
            // первого запуска файла нет — это не ошибка
        }
    }

    companion object {
        private const val FILE_NAME = "session.tsv"

        /** Человекочитаемое имя символики по id из broadcast сканера: 8 → EAN-13, 12 → EAN-8. */
        fun symbologyName(type: Int): String = when (type) {
            8 -> "EAN-13"
            12 -> "EAN-8"
            else -> "id $type"
        }
    }
}
