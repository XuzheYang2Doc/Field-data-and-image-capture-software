package com.fieldcapture.app.io

import android.content.Context
import android.net.Uri
import com.fieldcapture.app.data.ImportStats
import com.fieldcapture.app.data.PlotEntity
import com.fieldcapture.app.data.ROUTE_SNAKE
import com.fieldcapture.app.data.STATUS_PENDING
import com.fieldcapture.app.data.STATUS_UNAVAILABLE
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedInputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

data class ImportResult(
    val plots: List<PlotEntity>,
    val stats: ImportStats
)

private data class RawCell(
    val excelRow: Int,
    val excelColumn: Int,
    val text: String
)

object XlsxMapImporter {
    fun importMap(context: Context, uri: Uri, taskId: String, routeMode: String): ImportResult {
        val sharedStrings = readSharedStrings(context, uri)
        val sheetPath = findFirstSheetPath(context, uri)
            ?: throw IllegalArgumentException("没有在 Excel 中找到工作表")
        val cells = readSheetCells(context, uri, sheetPath, sharedStrings)
            .filter { it.text.isNotBlank() }
        if (cells.isEmpty()) {
            throw IllegalArgumentException("Excel 地图中没有可识别的小区")
        }

        val minRow = cells.minOf { it.excelRow }
        val minColumn = cells.minOf { it.excelColumn }
        val maxRow = cells.maxOf { it.excelRow }
        val maxColumn = cells.maxOf { it.excelColumn }

        val duplicateNames = cells
            .map { it.text.trim() }
            .filterNot { isUnavailableText(it) }
            .groupingBy { it }
            .eachCount()
            .filterValues { it > 1 }
            .map { "${it.key} x${it.value}" }
            .sorted()

        val plots = cells.map { cell ->
            val name = cell.text.trim()
            val (main, alias) = splitPlotName(name)
            PlotEntity(
                id = UUID.randomUUID().toString(),
                taskId = taskId,
                plotId = main,
                plotName = name,
                plotAlias = alias,
                columnIndex = cell.excelColumn - minColumn + 1,
                rowIndex = cell.excelRow - minRow + 1,
                excelRow = cell.excelRow,
                excelColumn = cell.excelColumn,
                sortOrder = -1,
                status = if (isUnavailableText(name)) STATUS_UNAVAILABLE else STATUS_PENDING
            )
        }.assignSortOrder(routeMode)

        val stats = ImportStats(
            rows = maxRow - minRow + 1,
            columns = maxColumn - minColumn + 1,
            totalCells = plots.size,
            unavailableCount = plots.count { it.status == STATUS_UNAVAILABLE },
            duplicateNames = duplicateNames
        )
        return ImportResult(plots, stats)
    }

    private fun List<PlotEntity>.assignSortOrder(routeMode: String): List<PlotEntity> {
        var order = 0
        val orderById = mutableMapOf<String, Int>()
        val byColumn = filterNot { it.status == STATUS_UNAVAILABLE }
            .groupBy { it.columnIndex }
            .toSortedMap()
        byColumn.entries.forEachIndexed { index, entry ->
            val sortedRows = entry.value.sortedBy { it.rowIndex }
                .let { if (routeMode == ROUTE_SNAKE && index % 2 == 1) it.asReversed() else it }
            sortedRows.forEach { plot -> orderById[plot.id] = order++ }
        }
        return map { plot -> plot.copy(sortOrder = orderById[plot.id] ?: -1) }
    }

    private fun readSharedStrings(context: Context, uri: Uri): List<String> {
        openZip(context, uri).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: return emptyList()
                if (entry.name != "xl/sharedStrings.xml") continue
                val parser = XmlPullParserFactory.newInstance().newPullParser()
                parser.setInput(zip, "UTF-8")
                val strings = mutableListOf<String>()
                var current: StringBuilder? = null
                var inText = false
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> when (parser.name) {
                            "si" -> current = StringBuilder()
                            "t" -> if (current != null) inText = true
                        }
                        XmlPullParser.TEXT -> if (inText) current?.append(parser.text)
                        XmlPullParser.END_TAG -> when (parser.name) {
                            "t" -> inText = false
                            "si" -> {
                                strings += current?.toString().orEmpty()
                                current = null
                            }
                        }
                    }
                    event = parser.next()
                }
                return strings
            }
        }
    }

    private fun findFirstSheetPath(context: Context, uri: Uri): String? {
        var fallback: String? = null
        openZip(context, uri).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: return fallback
                val name = entry.name
                if (name.startsWith("xl/worksheets/") && name.endsWith(".xml")) {
                    if (name == "xl/worksheets/sheet1.xml") return name
                    if (fallback == null) fallback = name
                }
            }
        }
    }

    private fun readSheetCells(
        context: Context,
        uri: Uri,
        sheetPath: String,
        sharedStrings: List<String>
    ): List<RawCell> {
        openZip(context, uri).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: return emptyList()
                if (entry.name != sheetPath) continue

                val parser = XmlPullParserFactory.newInstance().newPullParser()
                parser.setInput(zip, "UTF-8")
                val cells = mutableListOf<RawCell>()
                var currentRow = 0
                var inferredColumn = 0
                var cellRef: String? = null
                var cellType: String? = null
                var value: StringBuilder? = null
                var inValue = false

                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> when (parser.name) {
                            "row" -> {
                                currentRow = parser.getAttributeValue(null, "r")?.toIntOrNull()
                                    ?: (currentRow + 1)
                                inferredColumn = 0
                            }
                            "c" -> {
                                cellRef = parser.getAttributeValue(null, "r")
                                cellType = parser.getAttributeValue(null, "t")
                                value = StringBuilder()
                                if (cellRef == null) inferredColumn++
                            }
                            "v", "t" -> if (value != null) inValue = true
                        }
                        XmlPullParser.TEXT -> if (inValue) value?.append(parser.text)
                        XmlPullParser.END_TAG -> when (parser.name) {
                            "v", "t" -> inValue = false
                            "c" -> {
                                val rawValue = value?.toString().orEmpty()
                                val text = cellText(rawValue, cellType, sharedStrings).trim()
                                if (text.isNotEmpty()) {
                                    val column = cellRef?.let(::columnFromRef) ?: inferredColumn
                                    val row = cellRef?.let { rowFromRef(it, currentRow) } ?: currentRow
                                    inferredColumn = column
                                    cells += RawCell(row, column, text)
                                }
                                cellRef = null
                                cellType = null
                                value = null
                                inValue = false
                            }
                        }
                    }
                    event = parser.next()
                }
                return cells
            }
        }
    }

    private fun cellText(raw: String, type: String?, sharedStrings: List<String>): String {
        if (type == "s") {
            val index = raw.trim().toIntOrNull() ?: return ""
            return sharedStrings.getOrNull(index).orEmpty()
        }
        return raw
    }

    private fun splitPlotName(name: String): Pair<String, String?> {
        val trimmed = name.trim()
        val open = trimmed.indexOf('(')
        val close = trimmed.lastIndexOf(')')
        if (open > 0 && close > open) {
            return trimmed.substring(0, open).trim() to trimmed.substring(open + 1, close).trim().ifBlank { null }
        }
        val cOpen = trimmed.indexOf('（')
        val cClose = trimmed.lastIndexOf('）')
        if (cOpen > 0 && cClose > cOpen) {
            return trimmed.substring(0, cOpen).trim() to trimmed.substring(cOpen + 1, cClose).trim().ifBlank { null }
        }
        return trimmed to null
    }

    private fun isUnavailableText(text: String): Boolean {
        return when (text.trim().uppercase(Locale.ROOT)) {
            "缺失", "缺", "无", "NA", "N/A" -> true
            else -> false
        }
    }

    private fun columnFromRef(ref: String): Int {
        var column = 0
        for (char in ref) {
            when (char) {
                in 'A'..'Z' -> column = column * 26 + (char - 'A' + 1)
                in 'a'..'z' -> column = column * 26 + (char - 'a' + 1)
                else -> return column.coerceAtLeast(1)
            }
        }
        return column.coerceAtLeast(1)
    }

    private fun rowFromRef(ref: String, fallback: Int): Int {
        return ref.filter { it.isDigit() }.toIntOrNull() ?: fallback
    }

    private fun openZip(context: Context, uri: Uri): ZipInputStream {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("无法打开 Excel 文件")
        return ZipInputStream(BufferedInputStream(input))
    }
}
