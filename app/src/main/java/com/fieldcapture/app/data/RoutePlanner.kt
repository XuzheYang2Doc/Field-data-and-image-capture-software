package com.fieldcapture.app.data

fun List<PlotEntity>.withRouteOrder(routeMode: String, startCorner: String): List<PlotEntity> {
    var order = 0
    val orderById = mutableMapOf<String, Int>()
    val available = filterNot { it.status == STATUS_UNAVAILABLE }
    val columns = available.groupBy { it.columnIndex }
    val columnKeys = columns.keys.sorted().let { keys ->
        if (startCorner == START_TOP_RIGHT || startCorner == START_BOTTOM_RIGHT) keys.asReversed() else keys
    }
    val startFromBottom = startCorner == START_BOTTOM_LEFT || startCorner == START_BOTTOM_RIGHT

    columnKeys.forEachIndexed { index, column ->
        val rows = columns[column].orEmpty().sortedBy { it.rowIndex }
        val upward = if (routeMode == ROUTE_SNAKE) {
            if (startFromBottom) index % 2 == 0 else index % 2 == 1
        } else {
            startFromBottom
        }
        val orderedRows = if (upward) rows.asReversed() else rows
        orderedRows.forEach { plot -> orderById[plot.id] = order++ }
    }
    return map { plot -> plot.copy(sortOrder = orderById[plot.id] ?: -1) }
}

fun String.startCornerLabel(): String = when (this) {
    START_TOP_RIGHT -> "右上"
    START_BOTTOM_LEFT -> "左下"
    START_BOTTOM_RIGHT -> "右下"
    else -> "左上"
}
