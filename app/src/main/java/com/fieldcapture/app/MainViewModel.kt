package com.fieldcapture.app

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fieldcapture.app.data.FieldDatabase
import com.fieldcapture.app.data.PlotEntity
import com.fieldcapture.app.data.ROUTE_COLUMN
import com.fieldcapture.app.data.ROUTE_SNAKE
import com.fieldcapture.app.data.PhenotypeSpec
import com.fieldcapture.app.data.STATUS_COMPLETED
import com.fieldcapture.app.data.STATUS_PHOTOGRAPHED
import com.fieldcapture.app.data.STATUS_PENDING
import com.fieldcapture.app.data.STATUS_SKIPPED
import com.fieldcapture.app.data.STATUS_UNAVAILABLE
import com.fieldcapture.app.data.hasImageCapture
import com.fieldcapture.app.data.phenotypeSpecs
import com.fieldcapture.app.data.toPhenotypeJson
import com.fieldcapture.app.data.phenotypeValues
import com.fieldcapture.app.data.withPhenotypeSpecs
import com.fieldcapture.app.data.primaryPhenotypeSpec
import com.fieldcapture.app.data.quickPhenotypeSpecs
import com.fieldcapture.app.data.phenotypeSummary
import com.fieldcapture.app.data.TaskEntity
import com.fieldcapture.app.data.stats
import com.fieldcapture.app.data.withRouteOrder
import com.fieldcapture.app.io.ImageFileProvider
import com.fieldcapture.app.io.XlsxMapImporter
import com.fieldcapture.app.io.createPhotoFile
import com.fieldcapture.app.io.nowText
import com.fieldcapture.app.io.photoEntity
import com.fieldcapture.app.io.safeFileName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.room.withTransaction
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

sealed interface Screen {
    data object TaskList : Screen
    data object CreateTask : Screen
    data class TaskHome(val taskId: String) : Screen
    data class Map(val taskId: String) : Screen
    data class Capture(val taskId: String, val plotId: String, val autoLaunch: Boolean = false) : Screen
    data class Rating(val taskId: String, val plotId: String, val fromCapture: Boolean = false) : Screen
}

sealed interface UiEvent {
    data class Toast(val text: String) : UiEvent
    data class Speak(val text: String) : UiEvent
    data class SavePackage(val file: File, val suggestedName: String) : UiEvent
    data class SharePackage(
        val file: File,
        val mime: String,
        val title: String,
        val target: ShareTarget? = null
    ) : UiEvent
}

enum class ShareTarget(val label: String, val packageCandidates: List<String>) {
    QQ("QQ", listOf("com.tencent.mobileqq")),
    WECHAT("微信", listOf("com.tencent.mm")),
    QUARK("夸克网盘", listOf("com.quark.browser", "com.quark.browser.pad", "com.ucpro", "com.ucpro.pad"))
}

data class CaptureRequest(
    val uri: Uri,
    val taskId: String,
    val plotId: String,
    val file: File
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = FieldDatabase.get(application)
    private val dao = database.dao()
    private val eventsChannel = Channel<UiEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()

    var screen: Screen by mutableStateOf<Screen>(Screen.TaskList)
        private set

    var pendingCapture: CaptureRequest? by mutableStateOf(null)
        private set

    var continuousSession: Boolean by mutableStateOf(false)
        private set

    var busyText: String? by mutableStateOf(null)
        private set

    fun tasks(): Flow<List<TaskEntity>> = dao.observeTasks()

    fun task(taskId: String): Flow<TaskEntity?> = dao.observeTask(taskId)

    fun plots(taskId: String): Flow<List<PlotEntity>> = dao.observePlots(taskId)

    fun plot(plotId: String): Flow<PlotEntity?> = dao.observePlot(plotId)

    fun navigate(target: Screen) {
        continuousSession = false
        screen = target
    }

    fun createTask(
        name: String,
        routeMode: String,
        startCorner: String,
        imageCaptureEnabled: Boolean,
        continuousCapture: Boolean,
        voiceAnnounce: Boolean,
        phenotypeSpecs: List<PhenotypeSpec>,
        onCreated: (String) -> Unit
    ) {
        val taskId = UUID.randomUUID().toString()
        val now = nowText()
        val task = TaskEntity(
            id = taskId,
            name = name.trim(),
            createdAt = now,
            updatedAt = now,
            routeMode = routeMode,
            startCorner = startCorner,
            imageCaptureEnabled = imageCaptureEnabled,
            continuousCaptureEnabled = continuousCapture,
            voiceAnnounceEnabled = voiceAnnounce
        ).withPhenotypeSpecs(phenotypeSpecs)
        viewModelScope.launch {
            dao.upsertTask(task)
            screen = Screen.TaskHome(taskId)
            onCreated(taskId)
        }
    }

    fun renameTask(task: TaskEntity, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank() || trimmed == task.name) return
        viewModelScope.launch {
            dao.updateTask(task.copy(name = trimmed, updatedAt = nowText()))
            eventsChannel.send(UiEvent.Toast("任务已重命名"))
        }
    }

    fun duplicateTask(taskId: String) {
        viewModelScope.launch {
            try {
                val sourceTask = dao.getTask(taskId) ?: error("任务不存在")
                val sourcePlots = dao.getPlots(taskId)
                val now = nowText()
                val copyTaskId = UUID.randomUUID().toString()
                val copyTask = sourceTask.copy(
                    id = copyTaskId,
                    name = nextCopyName(sourceTask.name),
                    createdAt = now,
                    updatedAt = now
                )
                val copyPlots = sourcePlots.map { plot ->
                    plot.copy(
                        id = UUID.randomUUID().toString(),
                        taskId = copyTaskId,
                        status = if (plot.status == STATUS_UNAVAILABLE) STATUS_UNAVAILABLE else STATUS_PENDING,
                        rating = null,
                        note = null,
                        phenotypeData = ""
                    )
                }
                database.withTransaction {
                    dao.upsertTask(copyTask)
                    dao.insertPlots(copyPlots)
                }
                screen = Screen.TaskHome(copyTaskId)
                eventsChannel.send(UiEvent.Toast("任务已复制"))
            } catch (error: Throwable) {
                eventsChannel.send(UiEvent.Toast("复制失败：${error.message ?: "未知错误"}"))
            }
        }
    }

    fun updateTaskSettings(
        task: TaskEntity,
        continuousCapture: Boolean,
        voiceAnnounce: Boolean,
        routeMode: String,
        startCorner: String,
        imageCaptureEnabled: Boolean
    ) {
        viewModelScope.launch {
            val nextTask = task.copy(
                continuousCaptureEnabled = continuousCapture,
                voiceAnnounceEnabled = voiceAnnounce,
                routeMode = routeMode,
                startCorner = startCorner,
                imageCaptureEnabled = imageCaptureEnabled,
                updatedAt = nowText()
            )
            dao.updateTask(nextTask)
            if (routeMode != task.routeMode || startCorner != task.startCorner) {
                reorderPlots(nextTask)
            }
            eventsChannel.send(UiEvent.Toast("设置已保存"))
        }
    }

    private suspend fun reorderPlots(task: TaskEntity) {
        val plots = dao.getPlots(task.id).withRouteOrder(task.routeMode, task.startCorner)
        for (plot in plots) {
            dao.updatePlotSortOrder(plot.id, plot.sortOrder)
        }
    }

    fun saveTaskPhenotypes(task: TaskEntity, specs: List<PhenotypeSpec>) {
        viewModelScope.launch {
            val normalized = com.fieldcapture.app.data.normalizePhenotypeSpecs(specs)
            dao.updateTask(
                task.withPhenotypeSpecs(normalized).copy(
                    id = task.id,
                    createdAt = task.createdAt,
                    updatedAt = nowText()
                )
            )
            eventsChannel.send(UiEvent.Toast("表型配置已保存"))
        }
    }

    fun importExcel(taskId: String, uri: Uri) {
        viewModelScope.launch {
            busyText = "正在导入 Excel 地图"
            try {
                val task = dao.getTask(taskId) ?: error("任务不存在")
                val result = withContext(Dispatchers.IO) {
                    XlsxMapImporter.importMap(getApplication(), uri, taskId, task.routeMode, task.startCorner)
                }
                dao.replacePlots(taskId, result.plots)
                dao.updateTask(
                    task.copy(
                        mapRows = result.stats.rows,
                        mapColumns = result.stats.columns,
                        updatedAt = nowText()
                    )
                )
                val message = buildString {
                    append("导入 ${result.stats.totalCells} 个位置")
                    if (result.stats.unavailableCount > 0) append("，缺失 ${result.stats.unavailableCount}")
                    if (result.stats.duplicateNames.isNotEmpty()) append("，重复名 ${result.stats.duplicateNames.size} 个")
                }
                eventsChannel.send(UiEvent.Toast(message))
                screen = Screen.TaskHome(taskId)
            } catch (error: Throwable) {
                val detail = error.message?.takeIf(String::isNotBlank) ?: error.javaClass.simpleName
                eventsChannel.send(UiEvent.Toast("导入失败：$detail"))
                screen = Screen.TaskHome(taskId)
            } finally {
                busyText = null
            }
        }
    }

    fun startCapture(taskId: String, asContinuous: Boolean) {
        viewModelScope.launch {
            val task = dao.getTask(taskId) ?: return@launch
            val plot = dao.firstTodoPlot(taskId)
            if (plot == null) {
                eventsChannel.send(UiEvent.Toast("没有待采集小区"))
                if (task.voiceAnnounceEnabled) eventsChannel.send(UiEvent.Speak("已完成全部小区"))
                return@launch
            }
            continuousSession = asContinuous && task.continuousCaptureEnabled
            screen = routeForTask(task, plot, continuousSession)
        }
    }

    fun openPlot(taskId: String, plotId: String, autoLaunch: Boolean = false) {
        viewModelScope.launch {
            val task = dao.getTask(taskId) ?: return@launch
            val plot = dao.getPlot(plotId) ?: return@launch
            continuousSession = false
            screen = routeForTask(task, plot, autoLaunch)
        }
    }

    fun prepareCapture(task: TaskEntity, plot: PlotEntity): Uri? {
        return try {
            val request = runBlockingCapture(task, plot)
            pendingCapture = request
            request.uri
        } catch (error: Throwable) {
            viewModelScope.launch { eventsChannel.send(UiEvent.Toast("创建图片失败：${error.message}")) }
            null
        }
    }

    private fun runBlockingCapture(task: TaskEntity, plot: PlotEntity): CaptureRequest {
        val context = getApplication<Application>()
        // File creation is tiny and only touches app storage; keeping it synchronous avoids a visible delay before camera opens.
        val duplicateName = kotlinx.coroutines.runBlocking { dao.plotNameCount(task.id, plot.plotName) > 1 }
        val photoCount = kotlinx.coroutines.runBlocking { dao.photoCount(plot.id) }
        val file = createPhotoFile(context, task, plot, duplicateName, photoCount)
        return CaptureRequest(ImageFileProvider.uriForFile(file), task.id, plot.id, file)
    }

    fun onCaptureResult(success: Boolean) {
        val request = pendingCapture ?: return
        pendingCapture = null
        viewModelScope.launch {
            val task = dao.getTask(request.taskId) ?: return@launch
            val plot = dao.getPlot(request.plotId) ?: return@launch
            val file = request.file
            if (!success) {
                continuousSession = false
                eventsChannel.send(UiEvent.Toast("已取消拍照"))
                screen = Screen.Capture(task.id, plot.id, false)
                return@launch
            }
            if (!file.exists() || file.length() == 0L) {
                continuousSession = false
                eventsChannel.send(UiEvent.Toast("相机未返回有效原图，请重试"))
                screen = Screen.Capture(task.id, plot.id, false)
                return@launch
            }
            val existing = dao.photoCount(plot.id)
            dao.insertPhoto(photoEntity(task, plot, file, existing == 0))
            dao.updatePlotStatus(plot.id, STATUS_PHOTOGRAPHED)
            screen = Screen.Rating(task.id, plot.id, true)
        }
    }

    fun saveAssessment(task: TaskEntity, plot: PlotEntity, values: Map<String, String>) {
        viewModelScope.launch {
            val specs = task.phenotypeSpecs()
            val primary = specs.firstOrNull { it.quickEntry } ?: specs.firstOrNull()
            val primaryValue = primary?.let { values[it.id].orEmpty().trim().takeIf(String::isNotBlank) }
            dao.updatePlotAssessment(plot.id, primaryValue, values.toPhenotypeJson(), STATUS_COMPLETED)
            advance(task, plot, continuousSession)
        }
    }

    fun skipPlot(task: TaskEntity, plot: PlotEntity) {
        viewModelScope.launch {
            dao.updatePlotStatus(plot.id, STATUS_SKIPPED)
            advance(task, plot, false)
        }
    }

    fun pauseContinuous(taskId: String, plotId: String) {
        continuousSession = false
        screen = Screen.Capture(taskId, plotId, false)
        viewModelScope.launch { eventsChannel.send(UiEvent.Toast("已暂停连拍")) }
    }

    private suspend fun advance(task: TaskEntity, current: PlotEntity, keepContinuous: Boolean) {
        val next = dao.nextTodoPlot(task.id, current.sortOrder) ?: dao.firstTodoPlot(task.id)
        if (next == null || next.id == current.id) {
            continuousSession = false
            if (task.voiceAnnounceEnabled) eventsChannel.send(UiEvent.Speak("已完成全部小区"))
            eventsChannel.send(UiEvent.Toast("已完成全部小区"))
            screen = Screen.TaskHome(task.id)
            return
        }
        continuousSession = keepContinuous && task.continuousCaptureEnabled
        screen = routeForTask(task, next, continuousSession)
    }

    private fun routeForTask(task: TaskEntity, plot: PlotEntity, autoLaunch: Boolean): Screen {
        return if (task.imageCaptureEnabled && task.hasImageCapture()) {
            Screen.Capture(task.id, plot.id, autoLaunch)
        } else {
            Screen.Rating(task.id, plot.id, false)
        }
    }

    fun announceNext(task: TaskEntity, plot: PlotEntity) {
        if (task.voiceAnnounceEnabled) {
            viewModelScope.launch { eventsChannel.send(UiEvent.Speak("下一个：${plot.speechName()}")) }
        }
    }

    fun exportTaskPackage(taskId: String) {
        viewModelScope.launch {
            busyText = "正在打包任务数据"
            try {
                val task = dao.getTask(taskId) ?: error("任务不存在")
                val plots = dao.getPlots(taskId)
                val archive = buildTaskPackage(task, plots)
                eventsChannel.send(UiEvent.SavePackage(archive, taskPackageName(task)))
            } catch (error: Throwable) {
                eventsChannel.send(UiEvent.Toast("导出失败：${error.message ?: "未知错误"}"))
            } finally {
                busyText = null
            }
        }
    }

    fun shareTaskPackage(taskId: String, target: ShareTarget? = null) {
        viewModelScope.launch {
            busyText = "正在打包任务数据"
            try {
                val task = dao.getTask(taskId) ?: error("任务不存在")
                val plots = dao.getPlots(taskId)
                val archive = buildTaskPackage(task, plots)
                eventsChannel.send(
                    UiEvent.SharePackage(
                        file = archive,
                        mime = "application/zip",
                        title = "${task.name} 任务包",
                        target = target
                    )
                )
            } catch (error: Throwable) {
                eventsChannel.send(UiEvent.Toast("打包失败：${error.message ?: "未知错误"}"))
            } finally {
                busyText = null
            }
        }
    }

    private suspend fun buildTaskPackage(task: TaskEntity, plots: List<PlotEntity>): File {
        return withContext(Dispatchers.IO) {
            val context = getApplication<Application>()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date())
            val staging = File(context.cacheDir, "task_package_${task.id}_$stamp")
            val zipRoot = File(context.cacheDir, "task_packages")
            check(staging.exists() || staging.mkdirs()) { "无法创建临时目录" }
            check(zipRoot.exists() || zipRoot.mkdirs()) { "无法创建导出目录" }

            val photos = dao.photosForTask(task.id)
            val specs = task.phenotypeSpecs()
            val recordsFile = File(staging, "records.csv")
            val mapFile = File(staging, "map_status.csv")
            val infoFile = File(staging, "task_info.txt")
            val photosFile = File(staging, "photos.csv")
            val phenotypesFile = File(staging, "phenotypes.csv")
            val measurementsFile = File(staging, "measurements.csv")

            writeRecordsCsv(task, plots, photos, specs, recordsFile)
            writeMapCsv(task, plots, mapFile)
            writeTaskInfo(task, plots, photos, specs, infoFile)
            writePhotosCsv(photos, photosFile)
            writePhenotypesCsv(specs, phenotypesFile)
            writeMeasurementsCsv(plots, specs, measurementsFile)

            val archive = File(zipRoot, "${task.name.safeFileName()}_${stamp}_task.zip")
            ZipOutputStream(BufferedOutputStream(FileOutputStream(archive))).use { zip ->
                addZipFile(zip, recordsFile, "records.csv")
                addZipFile(zip, mapFile, "map_status.csv")
                addZipFile(zip, infoFile, "task_info.txt")
                addZipFile(zip, photosFile, "photos.csv")
                addZipFile(zip, phenotypesFile, "phenotypes.csv")
                addZipFile(zip, measurementsFile, "measurements.csv")
                for (photo in photos) {
                    val source = File(photo.originalPath)
                    if (source.exists() && source.isFile) {
                        addZipFile(zip, source, "photos/${source.name}")
                    }
                }
            }
            staging.deleteRecursively()
            archive
        }
    }

    private suspend fun writeRecordsCsv(
        task: TaskEntity,
        plots: List<PlotEntity>,
        photos: List<com.fieldcapture.app.data.PhotoEntity>,
        specs: List<PhenotypeSpec>,
        file: File
    ) {
        val photosByPlot = photos.groupBy { it.plotId }
        OutputStreamWriter(FileOutputStream(file), StandardCharsets.UTF_8).use { writer ->
            writer.write('\uFEFF'.code)
            writer.write("task_name,plot_id,plot_name,plot_alias,row,column,excel_row,excel_column,status,photo_count,photo_files,primary_field,primary_value,phenotype_summary\n")
            for (plot in plots) {
                val plotPhotos = photosByPlot[plot.id].orEmpty()
                val primary = task.primaryPhenotypeSpec()
                writer.write(
                    listOf(
                        task.name,
                        plot.plotId,
                        plot.plotName,
                        plot.plotAlias.orEmpty(),
                        plot.rowIndex.toString(),
                        plot.columnIndex.toString(),
                        plot.excelRow.toString(),
                        plot.excelColumn.toString(),
                        plot.status,
                        plotPhotos.size.toString(),
                        plotPhotos.joinToString(";") { it.filename },
                        primary?.displayLabel().orEmpty(),
                        plot.rating.orEmpty(),
                        plot.phenotypeSummary(specs)
                    ).joinToString(",") { it.csv() } + "\n"
                )
            }
        }
    }

    private fun writeMapCsv(task: TaskEntity, plots: List<PlotEntity>, file: File) {
        val byCell = plots.associateBy { it.rowIndex to it.columnIndex }
        val rows = maxOf(task.mapRows, plots.maxOfOrNull { it.rowIndex } ?: 1)
        val columns = maxOf(task.mapColumns, plots.maxOfOrNull { it.columnIndex } ?: 1)
        OutputStreamWriter(FileOutputStream(file), StandardCharsets.UTF_8).use { writer ->
            writer.write('\uFEFF'.code)
            for (row in 1..rows) {
                for (column in 1..columns) {
                    if (column > 1) writer.write(",")
                    val plot = byCell[row to column]
                    writer.write(plot?.let { "${it.displayName}[${it.status.label()}]".csv() }.orEmpty())
                }
                writer.write("\n")
            }
        }
    }

    private fun writeTaskInfo(
        task: TaskEntity,
        plots: List<PlotEntity>,
        photos: List<com.fieldcapture.app.data.PhotoEntity>,
        specs: List<PhenotypeSpec>,
        file: File
    ) {
        val stats = plots.stats()
        OutputStreamWriter(FileOutputStream(file), StandardCharsets.UTF_8).use { writer ->
            writer.write("task_name=${task.name.cleanInfoValue()}\n")
            writer.write("created_at=${task.createdAt.cleanInfoValue()}\n")
            writer.write("updated_at=${task.updatedAt.cleanInfoValue()}\n")
            writer.write("route_mode=${task.routeMode}\n")
            writer.write("start_corner=${task.startCorner}\n")
            writer.write("image_capture_enabled=${task.imageCaptureEnabled}\n")
            writer.write("quick_rating_enabled=${task.quickRatingEnabled}\n")
            writer.write("continuous_capture_enabled=${task.continuousCaptureEnabled}\n")
            writer.write("voice_announce_enabled=${task.voiceAnnounceEnabled}\n")
            writer.write("rating_field_name=${task.ratingFieldName.cleanInfoValue()}\n")
            writer.write("rating_options=${task.ratingOptions.cleanInfoValue()}\n")
            writer.write("phenotype_count=${specs.size}\n")
            writer.write("quick_phenotype_count=${specs.count { it.quickEntry }}\n")
            writer.write("capture_phenotype_count=${specs.count { it.captureImage }}\n")
            writer.write("phenotype_config=${task.phenotypeConfig.cleanInfoValue()}\n")
            writer.write("map_rows=${task.mapRows}\n")
            writer.write("map_columns=${task.mapColumns}\n")
            writer.write("plot_count=${stats.total}\n")
            writer.write("completed_count=${stats.completed}\n")
            writer.write("photographed_count=${stats.photographed}\n")
            writer.write("skipped_count=${stats.skipped}\n")
            writer.write("unavailable_count=${stats.unavailable}\n")
            writer.write("photo_count=${photos.size}\n")
        }
    }

    private fun writePhenotypesCsv(specs: List<PhenotypeSpec>, file: File) {
        OutputStreamWriter(FileOutputStream(file), StandardCharsets.UTF_8).use { writer ->
            writer.write('\uFEFF'.code)
            writer.write("field_id,category,field_name,unit,quick_entry,capture_image,options\n")
            for (spec in specs) {
                writer.write(
                    listOf(
                        spec.id,
                        spec.category,
                        spec.name,
                        spec.unit,
                        spec.quickEntry.toString(),
                        spec.captureImage.toString(),
                        spec.options
                    ).joinToString(",") { it.csv() } + "\n"
                )
            }
        }
    }

    private fun writeMeasurementsCsv(
        plots: List<PlotEntity>,
        specs: List<PhenotypeSpec>,
        file: File
    ) {
        OutputStreamWriter(FileOutputStream(file), StandardCharsets.UTF_8).use { writer ->
            writer.write('\uFEFF'.code)
            writer.write("plot_id,plot_name,field_id,category,field_name,unit,quick_entry,capture_image,value\n")
            for (plot in plots) {
                val values = plot.phenotypeValues()
                for (spec in specs) {
                    writer.write(
                        listOf(
                            plot.plotId,
                            plot.plotName,
                            spec.id,
                            spec.category,
                            spec.name,
                            spec.unit,
                            spec.quickEntry.toString(),
                            spec.captureImage.toString(),
                            values[spec.id].orEmpty()
                        ).joinToString(",") { it.csv() } + "\n"
                    )
                }
            }
        }
    }

    private fun writePhotosCsv(photos: List<com.fieldcapture.app.data.PhotoEntity>, file: File) {
        OutputStreamWriter(FileOutputStream(file), StandardCharsets.UTF_8).use { writer ->
            writer.write('\uFEFF'.code)
            writer.write("plot_id,filename,captured_at,file_size,is_primary,original_path\n")
            for (photo in photos) {
                writer.write(
                    listOf(
                        photo.plotId,
                        photo.filename,
                        photo.capturedAt,
                        photo.fileSize.toString(),
                        photo.isPrimary.toString(),
                        photo.originalPath
                    ).joinToString(",") { it.csv() } + "\n"
                )
            }
        }
    }

    private fun addZipFile(zip: ZipOutputStream, source: File, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        BufferedInputStream(source.inputStream()).use { input ->
            input.copyTo(zip)
        }
        zip.closeEntry()
    }
}

fun PlotEntity.speechName(): String = if (!plotAlias.isNullOrBlank()) "$plotId，$plotAlias" else displayName

fun String.label(): String = when (this) {
    STATUS_COMPLETED -> "完成"
    STATUS_PHOTOGRAPHED -> "已拍"
    STATUS_SKIPPED -> "跳过"
    STATUS_UNAVAILABLE -> "缺失"
    else -> "未完成"
}

fun String.csv(): String = "\"" + replace("\"", "\"\"") + "\""

private fun nextCopyName(base: String): String {
    val value = base.trim().ifBlank { "任务" }
    return if (value.endsWith("复制")) "$value 2" else "$value 复制"
}

private fun taskPackageName(task: TaskEntity): String {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date())
    return "${task.name.safeFileName()}_${stamp}_task.zip"
}

private fun String.cleanInfoValue(): String {
    return trim()
        .replace("\r", " ")
        .replace("\n", " ")
        .replace("=", "：")
}
