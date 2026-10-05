package org.example

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.CompletableFuture

/**
 * Загружает документацию по событиям из Google Таблицы (доступ "всем, у кого есть ссылка")
 * со всех её листов и находит строки, соответствующие событиям из текста.
 */
class GoogleSheetDocs(private val sheetUrl: String) {

    data class Sheet(val name: String, val gid: String)
    /** Строка листа с разметкой событий. sheetIndex — порядковый номер листа в таблице. */
    data class SheetRow(val sheetName: String, val sheetIndex: Int, val cells: Map<String, String>)
    data class Match(val eventName: String, val row: SheetRow)

    /** Описание параметра с листа-словаря («Параметры корзины» и т.п.). */
    data class ParamInfo(
        val name: String,
        val sheetName: String,
        val sheetIndex: Int,
        val details: Map<String, String>,
        val notes: MutableList<String> = mutableListOf()
    )

    class SheetData(val rows: List<SheetRow>, val params: List<ParamInfo>)

    private val idRegex = """/spreadsheets/d/([a-zA-Z0-9_-]+)""".toRegex()
    private val gidRegex = """[#?&]gid=(\d+)""".toRegex()
    private val sheetItemRegex = """items\.push\(\{name: "((?:[^"\\]|\\.)*)".*?gid: "(\d+)"""".toRegex()

    private val httpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(15))
        .build()

    private val spreadsheetId: String
        get() = idRegex.find(sheetUrl)?.groupValues?.get(1)
            ?: throw IllegalArgumentException("Не удалось найти ID таблицы в ссылке")

    /** Список листов таблицы. Если его не удалось получить — только лист из ссылки. */
    fun listSheets(): List<Sheet> {
        val fallback = listOf(Sheet("лист из ссылки", gidRegex.find(sheetUrl)?.groupValues?.get(1) ?: "0"))
        val html = try {
            get("https://docs.google.com/spreadsheets/d/$spreadsheetId/htmlview")
        } catch (e: Exception) {
            return fallback
        }
        val sheets = sheetItemRegex.findAll(html)
            .map { Sheet(unescapeJs(it.groupValues[1]), it.groupValues[2]) }
            .distinctBy { it.gid }
            .toList()
        return sheets.ifEmpty { fallback }
    }

    /**
     * Загружает все листы таблицы параллельно: строки листов с разметкой событий
     * и описания параметров с листов-словарей.
     */
    fun load(): SheetData {
        val sheets = listSheets()
        val futures = sheets.mapIndexed { index, sheet ->
            val url = "https://docs.google.com/spreadsheets/d/$spreadsheetId/export?format=csv&gid=${sheet.gid}"
            httpClient.sendAsync(request(url), HttpResponse.BodyHandlers.ofString(Charsets.UTF_8))
                .thenApply { response ->
                    val contentType = response.headers().firstValue("Content-Type").orElse("")
                    if (response.statusCode() == 200 && contentType.contains("csv")) parseCsv(response.body())
                    else null
                }
                .exceptionally { null }
                .thenApply { csv -> csv?.let { Triple(index, sheet.name, it) } }
        }
        CompletableFuture.allOf(*futures.toTypedArray()).join()
        val loaded = futures.mapNotNull { it.join() }
        if (loaded.isEmpty()) {
            throw IllegalStateException(
                "Не удалось загрузить ни одного листа таблицы. " +
                        "Проверьте, что доступ открыт для всех, у кого есть ссылка."
            )
        }
        val rows = mutableListOf<SheetRow>()
        val params = mutableListOf<ParamInfo>()
        for ((index, name, csv) in loaded) {
            val eventRows = parseEventSheet(name, index, csv)
            if (eventRows.isNotEmpty()) rows += eventRows else params += parseParamSheet(name, index, csv)
        }
        return SheetData(rows, params)
    }

    private fun normalizeHeader(row: List<String>) = row.map { it.trim().replace(Regex("\\s+"), " ") }

    private fun parseEventSheet(sheetName: String, sheetIndex: Int, rows: List<List<String>>): List<SheetRow> {
        // Шапка не всегда в первой строке — ищем строку с колонкой названия события
        val headerIndex = rows.take(5).indexOfFirst { row -> row.any { isEventNameColumn(it.trim()) } }
        if (headerIndex < 0) return emptyList()
        val header = normalizeHeader(rows[headerIndex])
        return rows.drop(headerIndex + 1).map { cells ->
            SheetRow(
                sheetName,
                sheetIndex,
                header.indices
                    .filter { header[it].isNotEmpty() && cells.getOrElse(it) { "" }.isNotBlank() }
                    .associate { header[it] to cells[it].trim() }
            )
        }
    }

    /**
     * Лист-словарь параметров: в шапке есть колонка с названием параметра («Название», «Название атрибута»).
     * Строки без названия с 1–2 ячейками — продолжение описания предыдущего параметра (примеры JSON и т.п.).
     */
    private fun parseParamSheet(sheetName: String, sheetIndex: Int, rows: List<List<String>>): List<ParamInfo> {
        val headerIndex = rows.take(5).indexOfFirst { row -> row.any { paramNameColumns.contains(it.trim().lowercase()) } }
        if (headerIndex < 0) return emptyList()
        val header = normalizeHeader(rows[headerIndex])
        val nameColumn = header.indexOfFirst { paramNameColumns.contains(it.lowercase()) }
        val result = mutableListOf<ParamInfo>()
        for (cells in rows.drop(headerIndex + 1)) {
            val name = cells.getOrElse(nameColumn) { "" }.trim()
            val details = header.indices
                .filter { it != nameColumn && cells.getOrElse(it) { "" }.isNotBlank() }
                .associate { header[it].ifEmpty { "описание" } to cells[it].trim() }
            if (paramNameRegex.matches(name)) {
                result += ParamInfo(name, sheetName, sheetIndex, details)
            } else if (name.isEmpty() && details.size in 1..2) {
                // 3+ заполненных ячейки без названия — это параметр, у которого забыли название, а не продолжение
                result.lastOrNull()?.notes?.add(details.values.joinToString(" | "))
            }
        }
        return result
    }

    private val eventNameKeys = setOf("event_name", "eventName", "event")
    private val paramNameColumns = setOf("название", "название атрибута", "device")
    private val paramNameRegex = """[A-Za-z][A-Za-z0-9_]*""".toRegex()

    private fun isEventNameColumn(header: String): Boolean {
        val h = header.lowercase()
        return h.contains("event_name") || h == "event name" || h == "событие"
    }

    /**
     * Ищет в тексте события имена событий, описанные в таблице (с учётом шаблонов вида {view|click}, {page}).
     * Если в тексте есть поле event_name (или event), ищем только по нему — иначе в доку попадут
     * события из значений атрибутов (например source_click).
     */
    fun findMatches(eventText: String, rows: List<SheetRow>): List<Match> {
        val tokens = eventNames(eventText).ifEmpty {
            """[A-Za-z0-9_]+""".toRegex().findAll(eventText).map { it.value }.toSet()
        }
        val result = mutableListOf<Match>()
        for (row in rows) {
            for ((column, name) in row.cells) {
                if (!isEventNameColumn(column) || !name.contains('_')) continue
                val regex = templateToRegex(name)
                val found = tokens.firstOrNull { regex.matches(it) } ?: continue
                result.add(Match(found, row))
                break
            }
        }
        return result
    }

    private fun eventNames(eventText: String): Set<String> =
        """(?<![A-Za-z0-9_])["']?(?:event_name|eventName|event)["']?\s*[:=]\s*["']?([A-Za-z0-9_]+)""".toRegex()
            .findAll(eventText).map { it.groupValues[1] }.toSet()

    fun formatDocumentation(matches: List<Match>): String = matches.joinToString("\n\n") { match ->
        val cells = match.row.cells
        val platforms = cells.keys.filter { it.lowercase() in setOf("android", "andr", "ios") }
        val attributes = cells.filterKeys { it.startsWith("attribute") }.values
        buildString {
            appendLine("Событие: ${match.eventName}")
            appendLine("Лист: ${match.row.sheetName}")
            if (platforms.isNotEmpty()) appendLine("Отметка реализации в таблице: ${platforms.joinToString()}")
            cells.filterKeys { !it.startsWith("attribute") && it !in platforms }
                .forEach { (key, value) -> appendLine("$key: $value") }
            if (attributes.isNotEmpty()) appendLine("Параметры (attributes): ${attributes.joinToString(", ")}")
        }.trimEnd()
    }

    /**
     * Описания параметров события из листов-словарей: параметры из разметки найденных строк
     * и ключи, которые есть в самом событии. Для каждого параметра берётся словарь, ближайший
     * по порядку листов после листа с событием (Cart → «Параметры корзины»).
     */
    fun formatParameters(eventText: String, matches: List<Match>, params: List<ParamInfo>): String {
        if (matches.isEmpty() || params.isEmpty()) return ""
        val docParams = matches.flatMap { match ->
            match.row.cells.filterKeys { it.startsWith("attribute") || it.contains("attributes") }.values
                .flatMap { it.split(',', '\n', ';') }
        }
        val eventKeys = """"([A-Za-z_][A-Za-z0-9_]*)"\s*:(?!\s*[{\[])""".toRegex().findAll(eventText).map { it.groupValues[1] }
        val names = (docParams + eventKeys).map { it.trim() }.filter { paramNameRegex.matches(it) && it !in eventNameKeys }.distinct()
        val byName = params.groupBy { it.name }
        val eventSheets = matches.map { it.row.sheetIndex }.distinct()
        fun distance(param: ParamInfo) = eventSheets.minOf { sheet ->
            val d = param.sheetIndex - sheet
            if (d > 0) d else 1000 - d // словари после листа события в приоритете
        }
        val described = names.mapNotNull { name -> byName[name]?.minByOrNull { distance(it) } }
        val missing = names.filter { it !in byName }
        if (described.isEmpty()) return ""
        return buildString {
            appendLine("=== Описание параметров (листы-словари) ===")
            for (param in described) {
                val text = (param.details.map { (k, v) -> "$k: $v" } + param.notes).joinToString("; ")
                appendLine("${param.name} [${param.sheetName}] — ${text.replace('\n', ' ').take(500)}")
            }
            if (missing.isNotEmpty()) append("\nНет в словарях: ${missing.joinToString(", ")}")
        }.trimEnd()
    }

    private fun request(url: String) = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build()

    private fun get(url: String): String {
        val response = httpClient.send(request(url), HttpResponse.BodyHandlers.ofString(Charsets.UTF_8))
        if (response.statusCode() != 200) throw IllegalStateException("HTTP ${response.statusCode()}")
        return response.body()
    }

    private fun unescapeJs(text: String): String =
        """\\(x[0-9a-fA-F]{2}|u[0-9a-fA-F]{4}|.)""".toRegex().replace(text) {
            val code = it.groupValues[1]
            when {
                code.length > 1 && (code[0] == 'x' || code[0] == 'u') -> code.substring(1).toInt(16).toChar().toString()
                else -> code
            }
        }

    private fun templateToRegex(template: String): Regex {
        val pattern = StringBuilder()
        var i = 0
        while (i < template.length) {
            val c = template[i]
            if (c == '{') {
                val end = template.indexOf('}', i)
                if (end > i) {
                    val inner = template.substring(i + 1, end)
                    pattern.append(
                        if (inner.contains('|')) "(" + inner.split('|').joinToString("|") { Regex.escape(it.trim()) } + ")"
                        else "[A-Za-z0-9]+"
                    )
                    i = end + 1
                    continue
                }
            }
            pattern.append(Regex.escape(c.toString()))
            i++
        }
        return Regex(pattern.toString())
    }

    private fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"'); i++
                    } else inQuotes = false
                } else field.append(c)
            } else when (c) {
                '"' -> inQuotes = true
                ',' -> { row.add(field.toString()); field.clear() }
                '\r' -> {}
                '\n' -> { row.add(field.toString()); field.clear(); rows.add(row); row = mutableListOf() }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString()); rows.add(row)
        }
        return rows
    }
}
