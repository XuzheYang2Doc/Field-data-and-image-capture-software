package com.fieldcapture.app.io

import android.content.Context
import android.os.Environment
import com.fieldcapture.app.data.PhotoEntity
import com.fieldcapture.app.data.PlotEntity
import com.fieldcapture.app.data.TaskEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

fun createPhotoFile(
    context: Context,
    task: TaskEntity,
    plot: PlotEntity,
    duplicateName: Boolean,
    existingPhotoCount: Int
): File {
    val root = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
    val dir = File(root, "tasks/${task.id}/images/originals")
    check(dir.exists() || dir.mkdirs()) { "无法创建图片目录" }
    val date = SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(Date())
    val baseName = buildString {
        append(date)
        append("_")
        append(task.name.safeFileName())
        append("_")
        append(plot.displayName.safeFileName())
        if (duplicateName) append("_R${plot.rowIndex.two()}_C${plot.columnIndex.two()}")
        if (existingPhotoCount > 0) append("_${(existingPhotoCount + 1).two()}")
    }
    var file = File(dir, "$baseName.jpg")
    var guard = existingPhotoCount + 2
    while (file.exists()) {
        file = File(dir, "${baseName}_${guard.two()}.jpg")
        guard++
    }
    return file
}

fun photoEntity(task: TaskEntity, plot: PlotEntity, file: File, isPrimary: Boolean): PhotoEntity {
    return PhotoEntity(
        id = UUID.randomUUID().toString(),
        taskId = task.id,
        plotId = plot.id,
        originalPath = file.absolutePath,
        filename = file.name,
        capturedAt = nowText(),
        fileSize = file.length(),
        isPrimary = isPrimary
    )
}

fun nowText(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())

fun String.safeFileName(): String {
    var value = trim()
        .replace('（', '_')
        .replace('）', '_')
        .replace('(', '_')
        .replace(')', '_')
        .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
        .replace(Regex("_+"), "_")
        .trim('_')
    if (value.isBlank()) value = "未命名"
    return value.take(80)
}

private fun Int.two(): String = "%02d".format(this)
