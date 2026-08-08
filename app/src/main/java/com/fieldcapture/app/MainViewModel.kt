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
import com.fieldcapture.app.data.STATUS_COMPLETED
import com.fieldcapture.app.data.STATUS_PHOTOGRAPHED
import com.fieldcapture.app.data.STATUS_SKIPPED
import com.fieldcapture.app.data.STATUS_UNAVAILABLE
import com.fieldcapture.app.data.TaskEntity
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
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface Screen {
    data object TaskList : Screen
    data object CreateTask : Screen
    data class TaskHome(val taskId: String) : Screen
    data class Map(val taskId: String) : Screen
    data class Capture(val taskId: String, val plotId: String, val autoLaunch: Boolean = false) : Screen
    data class Rating(val taskId: String, val plotId: String) : Screen
}

sealed interface UiEvent {
    data class Toast(val text: String) : UiEvent
    data class Speak(val text: String) : UiEvent
}

data class CaptureRequest(
    val uri: Uri,
    val taskId: String,
    val plotId: String,
    val file: File
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = FieldDatabase.get(application).dao()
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
        quickRating: Boolean,
        continuousCapture: Boolean,
        voiceAnnounce: Boolean,
        ratingFieldName: String,
        ratingOptions: String,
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
            quickRatingEnabled = quickRating,
            continuousCaptureEnabled = continuousCapture,
            voiceAnnounceEnabled = voiceAnnounce,
            ratingFieldName = ratingFieldName.ifBlank { "病害等级" },
            ratingOptions = ratingOptions.ifBlank { "0,1,2,3,4,5" }
        )
        viewModelScope.launch {
            dao.upsertTask(task)
            screen = Screen.TaskHome(taskId)
            onCreated(taskId)
        }
    }

    fun updateTaskSettings(
        task: TaskEntity,
        quickRating: Boolean,
        continuousCapture: Boolean,
        voiceAnnounce: Boolean,
        routeMode: String
    ) {
        viewModelScope.launch {
            val fixedContinuous = continuousCapture && !quickRating
            dao.updateTask(
                task.copy(
                    quickRatingEnabled = quickRating,
                    continuousCaptureEnabled = fixedContinuous,
                    voiceAnnounceEnabled = voiceAnnounce,
                    routeMode = routeMode,
                    updatedAt = nowText()
                )
            )
            eventsChannel.send(UiEvent.Toast("设置已保存"))
        }
    }

    fun importExcel(taskId: String, uri: Uri) {
        viewModelScope.launch {
            busyText = "正在导入 Excel 地图"
            try {
                val task = dao.getTask(taskId) ?: error("任务不存在")
                val result = withContext(Dispatchers.IO) {
                    XlsxMapImporter.importMap(getApplication(), uri, taskId, task.routeMode)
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
                    if (result.stats.duplicateNames.isNotEmpty()) append("，重复名 ${result.stats.duplicateNames.size} 类")
                }
                eventsChannel.send(UiEvent.Toast(message))
                screen = Screen.TaskHome(taskId)
            } catch (error: Throwable) {
                eventsChannel.send(UiEvent.Toast("导入失败：${error.message ?: "未知错误"}"))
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
            continuousSession = asContinuous && task.continuousCaptureEnabled && !task.quickRatingEnabled
            screen = Screen.Capture(taskId, plot.id, continuousSession)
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
            if (task.quickRatingEnabled) {
                dao.updatePlotStatus(plot.id, STATUS_PHOTOGRAPHED)
                continuousSession = false
                screen = Screen.Rating(task.id, plot.id)
            } else {
                dao.updatePlotStatus(plot.id, STATUS_COMPLETED)
                advance(task, plot, continuousSession)
            }
        }
    }

    fun rateAndAdvance(task: TaskEntity, plot: PlotEntity, rating: String?) {
        viewModelScope.launch {
            dao.updatePlotRating(plot.id, rating, STATUS_COMPLETED)
            advance(task, plot, false)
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
        continuousSession = keepContinuous && task.continuousCaptureEnabled && !task.quickRatingEnabled
        screen = Screen.Capture(task.id, next.id, continuousSession)
    }

    fun announceNext(task: TaskEntity, plot: PlotEntity) {
        if (task.voiceAnnounceEnabled) {
            viewModelScope.launch { eventsChannel.send(UiEvent.Speak("下一个：${plot.speechName()}")) }
        }
    }

    fun exportTask(taskId: String) {
        viewModelScope.launch {
            try {
                val task = dao.getTask(taskId) ?: error("任务不存在")
                val plots = dao.getPlots(taskId)
                val exportDir = withContext(Dispatchers.IO) {
                    val root = File(getApplication<Application>().getExternalFilesDir(null), "exports")
                    val dirName = "${task.name.safeFileName()}_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date())}"
                    val dir = File(root, dirName)
                    check(dir.exists() || dir.mkdirs()) { "无法创建导出目录" }
                    writeRecordsCsv(task, plots, File(dir, "records.csv"))
                    writeMapCsv(task, plots, File(dir, "map_status.csv"))
                    dir
                }
                eventsChannel.send(UiEvent.Toast("已导出：${exportDir.absolutePath}"))
            } catch (error: Throwable) {
                eventsChannel.send(UiEvent.Toast("导出失败：${error.message ?: "未知错误"}"))
            }
        }
    }

    private suspend fun writeRecordsCsv(task: TaskEntity, plots: List<PlotEntity>, file: File) {
        OutputStreamWriter(FileOutputStream(file), StandardCharsets.UTF_8).use { writer ->
            writer.write('\uFEFF'.code)
            writer.write("task_name,plot_id,plot_name,plot_alias,row,column,excel_row,excel_column,status,photo_count,photo_files,rating_field,rating\n")
            for (plot in plots) {
                val photos = dao.photosForPlot(plot.id)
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
                        photos.size.toString(),
                        photos.joinToString(";") { it.filename },
                        task.ratingFieldName,
                        plot.rating.orEmpty()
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
