package com.fieldcapture.app

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fieldcapture.app.data.PlotEntity
import com.fieldcapture.app.data.PhenotypeSpec
import com.fieldcapture.app.data.ROUTE_COLUMN
import com.fieldcapture.app.data.ROUTE_SNAKE
import com.fieldcapture.app.data.START_BOTTOM_LEFT
import com.fieldcapture.app.data.START_BOTTOM_RIGHT
import com.fieldcapture.app.data.START_TOP_LEFT
import com.fieldcapture.app.data.START_TOP_RIGHT
import com.fieldcapture.app.data.STATUS_COMPLETED
import com.fieldcapture.app.data.STATUS_PHOTOGRAPHED
import com.fieldcapture.app.data.STATUS_SKIPPED
import com.fieldcapture.app.data.STATUS_UNAVAILABLE
import com.fieldcapture.app.data.TaskEntity
import com.fieldcapture.app.data.defaultPhenotypeSpecs
import com.fieldcapture.app.data.phenotypeSpecs
import com.fieldcapture.app.data.phenotypeSummary
import com.fieldcapture.app.data.phenotypeValues
import com.fieldcapture.app.data.hasImageCapture
import com.fieldcapture.app.data.startCornerLabel
import com.fieldcapture.app.data.stats
import java.io.File
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private val viewModel: MainViewModel by viewModels()
    private lateinit var assetSpeechPlayer: AssetSpeechPlayer
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechWarningShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        assetSpeechPlayer = AssetSpeechPlayer(this)
        try {
            tts = TextToSpeech(this, this)
        } catch (_: Throwable) {
            ttsReady = false
        }

        setContent {
            FieldTheme {
                val context = LocalContext.current
                var pendingImportTaskId by remember { mutableStateOf<String?>(null) }
                var pendingPackageFile by remember { mutableStateOf<File?>(null) }
                val excelLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    val taskId = pendingImportTaskId
                    pendingImportTaskId = null
                    if (uri != null && taskId != null) {
                        try {
                            context.contentResolver.takePersistableUriPermission(
                                uri,
                                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (_: Throwable) {
                        }
                        viewModel.importExcel(taskId, uri)
                    } else if (taskId != null) {
                        Toast.makeText(context, "已取消导入", Toast.LENGTH_LONG).show()
                    }
                }
                val savePackageLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/zip")
                ) { uri ->
                    val pendingFile = pendingPackageFile
                    pendingPackageFile = null
                    if (uri != null && pendingFile != null) {
                        try {
                            context.contentResolver.openOutputStream(uri)?.use { output ->
                                pendingFile.inputStream().use { input -> input.copyTo(output) }
                            } ?: error("无法打开保存位置")
                            Toast.makeText(context, "已保存任务包", Toast.LENGTH_LONG).show()
                        } catch (error: Throwable) {
                            Toast.makeText(context, "保存失败：${error.message ?: "未知错误"}", Toast.LENGTH_LONG).show()
                        }
                    } else if (pendingFile != null) {
                        Toast.makeText(context, "已取消导出", Toast.LENGTH_LONG).show()
                    }
                }
                val cameraLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.TakePicture()
                ) { success ->
                    viewModel.onCaptureResult(success)
                }

                LaunchedEffect(Unit) {
                    viewModel.events.collect { event ->
                        when (event) {
                            is UiEvent.Toast -> Toast.makeText(context, event.text, Toast.LENGTH_LONG).show()
                            is UiEvent.Speak -> speak(event.text)
                            is UiEvent.SavePackage -> {
                                pendingPackageFile = event.file
                                savePackageLauncher.launch(event.suggestedName)
                            }
                            is UiEvent.SharePackage -> sharePackage(event.file, event.mime, event.title, event.target)
                        }
                    }
                }

                val screen = viewModel.screen
                BackHandler(enabled = screen !is Screen.TaskList) {
                    when (screen) {
                        is Screen.TaskHome -> viewModel.navigate(Screen.TaskList)
                        is Screen.Map -> viewModel.navigate(Screen.TaskHome(screen.taskId))
                        is Screen.Capture -> viewModel.pauseContinuous(screen.taskId, screen.plotId)
                        is Screen.Rating -> {
                            if (screen.fromCapture) {
                                viewModel.navigate(Screen.Capture(screen.taskId, screen.plotId, false))
                            } else {
                                viewModel.navigate(Screen.TaskHome(screen.taskId))
                            }
                        }
                        else -> viewModel.navigate(Screen.TaskList)
                    }
                }

                Box(Modifier.fillMaxSize()) {
                    when (screen) {
                        Screen.TaskList -> TaskListScreen(viewModel)
                        Screen.CreateTask -> CreateTaskScreen(
                            viewModel = viewModel,
                            onPickExcel = { taskId ->
                                pendingImportTaskId = taskId
                                excelLauncher.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "application/octet-stream",
                                        "*/*"
                                    )
                                )
                            }
                        )
                        is Screen.TaskHome -> TaskHomeScreen(
                            viewModel = viewModel,
                            taskId = screen.taskId,
                            onPickExcel = {
                                pendingImportTaskId = screen.taskId
                                excelLauncher.launch(
                                    arrayOf(
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "application/octet-stream",
                                        "*/*"
                                    )
                                )
                            }
                        )
                        is Screen.Map -> MapScreen(viewModel, screen.taskId)
                        is Screen.Capture -> CaptureScreen(
                            viewModel = viewModel,
                            taskId = screen.taskId,
                            plotId = screen.plotId,
                            autoLaunch = screen.autoLaunch,
                            onCamera = { task, plot ->
                                viewModel.prepareCapture(task, plot)?.let { cameraLauncher.launch(it) }
                            }
                        )
                        is Screen.Rating -> RatingScreen(
                            viewModel = viewModel,
                            taskId = screen.taskId,
                            plotId = screen.plotId,
                            fromCapture = screen.fromCapture,
                            onCamera = { task, plot ->
                                viewModel.prepareCapture(task, plot)?.let { cameraLauncher.launch(it) }
                            }
                        )
                    }

                    viewModel.busyText?.let { text ->
                        BusyOverlay(text)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        assetSpeechPlayer.release()
        super.onDestroy()
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            ttsReady = false
            return
        }
        ttsReady = configureChineseTts()
    }

    private fun speak(text: String) {
        if (ttsReady) {
            val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "field-capture-${System.currentTimeMillis()}")
            if (result != TextToSpeech.ERROR) return
            ttsReady = false
        }
        if (!assetSpeechPlayer.speak(text)) showSpeechWarning()
    }

    private fun configureChineseTts(): Boolean {
        val engine = tts ?: return false
        val bestVoice = engine.voices
            ?.asSequence()
            ?.filter { voice ->
                val tag = voice.locale.toLanguageTag().lowercase(Locale.ROOT)
                tag.startsWith("zh")
            }
            ?.sortedWith(
                compareBy<Voice> { it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
                    .thenBy { it.latency }
                    .thenBy { it.name }
            )
            ?.firstOrNull()

        if (bestVoice != null && engine.setVoice(bestVoice) == TextToSpeech.SUCCESS) {
            engine.setPitch(0.98f)
            engine.setSpeechRate(1.18f)
            return true
        }

        val locales = listOf(Locale.CHINA, Locale.SIMPLIFIED_CHINESE, Locale.CHINESE)
        for (locale in locales) {
            val languageState = engine.setLanguage(locale)
            if (languageState != TextToSpeech.LANG_MISSING_DATA &&
                languageState != TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                engine.setPitch(1.0f)
                engine.setSpeechRate(1.18f)
                return true
            }
        }
        return false
    }

    private fun sharePackage(file: File, mime: String, title: String, target: ShareTarget? = null) {
        try {
            val uri = com.fieldcapture.app.io.ImageFileProvider.uriForFile(file, mime)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newUri(contentResolver, title, uri)
            }
            if (target != null) {
                for (packageName in target.packageCandidates) {
                    try {
                        startActivity(Intent(intent).setPackage(packageName))
                        return
                    } catch (_: ActivityNotFoundException) {
                    } catch (_: SecurityException) {
                    }
                }
                Toast.makeText(this, "${target.label} 未安装，已打开系统分享", Toast.LENGTH_LONG).show()
            }
            startActivity(Intent.createChooser(intent, title))
        } catch (error: Throwable) {
            Toast.makeText(this, "分享失败：${error.message ?: "未知错误"}", Toast.LENGTH_LONG).show()
        }
    }

    private fun showSpeechWarning() {
        if (speechWarningShown) return
        speechWarningShown = true
        runOnUiThread {
            Toast.makeText(this, "内置中文播报资源不可用，请检查媒体音量", Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
private fun FieldTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Color(0xFF2F7D51),
        onPrimary = Color.White,
        secondary = Color(0xFF6A7D3A),
        background = Color(0xFFF7F8F5),
        surface = Color.White,
        onSurface = Color(0xFF1F2B24),
        surfaceVariant = Color(0xFFE7ECE5)
    )
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
private fun TaskListScreen(viewModel: MainViewModel) {
    val tasks by viewModel.tasks().collectAsState(initial = emptyList())
    Page {
        Text("田间图像采集", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("导入 Excel 地图，按路线拍原图；可连拍，也可边拍边评。", color = Muted)
        Spacer(Modifier.height(12.dp))
        PrimaryButton("新建任务", Modifier.fillMaxWidth()) { viewModel.navigate(Screen.CreateTask) }
        Spacer(Modifier.height(12.dp))
        if (tasks.isEmpty()) {
            EmptyText("还没有任务。先新建任务，再直接选择田间地图 Excel。")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(items = tasks, key = { task: TaskEntity -> task.id }) { task: TaskEntity ->
                    TaskCard(viewModel, task)
                }
            }
        }
    }
}

@Composable
private fun TaskCard(viewModel: MainViewModel, task: TaskEntity) {
    val plots by viewModel.plots(task.id).collectAsState(initial = emptyList())
    val stats = plots.stats()
    val hasImageCapture = task.imageCaptureEnabled && task.hasImageCapture()
    val actionLabel = if (hasImageCapture) "继续采集" else "继续录入"
    val imageLabel = if (hasImageCapture) "图像 开" else "图像 关"
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(8.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(task.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${stats.done}/${stats.total} 完成  ${stats.percent}% · ${task.routeMode.routeLabel()} · 起点 ${task.startCorner.startCornerLabel()}", color = Muted)
            Text("表型 ${task.phenotypeSummary()} · $imageLabel · 连续 ${task.continuousCaptureEnabled.onOff()} · 语音 ${task.voiceAnnounceEnabled.onOff()}", color = Muted, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { viewModel.navigate(Screen.TaskHome(task.id)) }, modifier = Modifier.weight(1f)) { Text("打开") }
                OutlinedButton(onClick = { viewModel.duplicateTask(task.id) }, modifier = Modifier.weight(1f)) { Text("复制") }
                Button(onClick = { viewModel.startCapture(task.id, false) }, modifier = Modifier.weight(1f)) { Text(actionLabel) }
            }
        }
    }
}

@Composable
private fun CreateTaskScreen(viewModel: MainViewModel, onPickExcel: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var routeMode by remember { mutableStateOf(ROUTE_SNAKE) }
    var startCorner by remember { mutableStateOf(START_TOP_LEFT) }
    var imageCaptureEnabled by remember { mutableStateOf(true) }
    var continuous by remember { mutableStateOf(true) }
    var voice by remember { mutableStateOf(true) }
    var specs by remember { mutableStateOf(defaultPhenotypeSpecs()) }
    val context = LocalContext.current

    PageScrollable {
        Text("新建任务", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("直接导入地图式 Excel，再按表型配置逐小区采集。", color = Muted)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(name, { name = it }, label = { Text("任务名称") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(10.dp))
        Text("采集路线", fontWeight = FontWeight.Bold)
        RoutePicker(routeMode) { routeMode = it }
        Text("地图起点", fontWeight = FontWeight.Bold)
        StartCornerPicker(startCorner) { startCorner = it }
        SettingSwitch("拍摄图像", imageCaptureEnabled) { imageCaptureEnabled = it }
        SettingSwitch("连拍", continuous) {
            continuous = it
        }
        SettingSwitch("播报下一个小区名称", voice) { voice = it }
        Spacer(Modifier.height(10.dp))
        SectionTitle("表型配置")
        Text("可添加病害等级、株高、叶长等字段；勾选快评的字段会进入录入流程，关闭拍照则不会调用相机。", color = Muted)
        PhenotypeSpecEditor(specs = specs, onChange = { specs = it })
        Spacer(Modifier.height(14.dp))
        PrimaryButton("创建并导入 Excel 地图", Modifier.fillMaxWidth()) {
            if (name.trim().isBlank()) {
                Toast.makeText(context, "请先填写任务名称", Toast.LENGTH_LONG).show()
            } else {
                viewModel.createTask(
                    name = name,
                    routeMode = routeMode,
                    startCorner = startCorner,
                    imageCaptureEnabled = imageCaptureEnabled,
                    continuousCapture = continuous,
                    voiceAnnounce = voice,
                    phenotypeSpecs = specs,
                    onCreated = onPickExcel
                )
            }
        }
        TextButton(onClick = { viewModel.navigate(Screen.TaskList) }) { Text("返回任务列表") }
    }
}

@Composable
private fun TaskHomeScreen(viewModel: MainViewModel, taskId: String, onPickExcel: () -> Unit) {
    val task by viewModel.task(taskId).collectAsState(initial = null)
    val plots by viewModel.plots(taskId).collectAsState(initial = emptyList())
    val currentTask = task ?: return Loading("正在读取任务")
    val stats = plots.stats()
    var taskName by remember(currentTask.id, currentTask.name) { mutableStateOf(currentTask.name) }
    var routeMode by remember(currentTask.routeMode) { mutableStateOf(currentTask.routeMode) }
    var startCorner by remember(currentTask.startCorner) { mutableStateOf(currentTask.startCorner) }
    var imageCaptureEnabled by remember(currentTask.imageCaptureEnabled) { mutableStateOf(currentTask.imageCaptureEnabled) }
    var continuous by remember(currentTask.continuousCaptureEnabled) { mutableStateOf(currentTask.continuousCaptureEnabled) }
    var voice by remember(currentTask.voiceAnnounceEnabled) { mutableStateOf(currentTask.voiceAnnounceEnabled) }
    var specs by remember(currentTask.phenotypeConfig) { mutableStateOf(currentTask.phenotypeSpecs()) }
    val hasImageCapture = currentTask.imageCaptureEnabled && currentTask.hasImageCapture()
    val startLabel = when {
        hasImageCapture && stats.done == 0 -> "开始采集"
        hasImageCapture -> "继续采集"
        stats.done == 0 -> "开始录入"
        else -> "继续录入"
    }
    val continuousLabel = if (hasImageCapture) "开始连拍" else "开始连续录入"
    val saveSettings = {
        viewModel.updateTaskSettings(
            task = currentTask,
            continuousCapture = continuous,
            voiceAnnounce = voice,
            routeMode = routeMode,
            startCorner = startCorner,
            imageCaptureEnabled = imageCaptureEnabled
        )
    }

    PageScrollable {
        Text(currentTask.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("${stats.done}/${stats.total} 完成  ${stats.percent}% · 地图 ${currentTask.mapRows} 行 x ${currentTask.mapColumns} 列", color = Muted)
        Text("表型 ${currentTask.phenotypeSummary()}", color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = taskName,
                onValueChange = { taskName = it },
                label = { Text("任务名称") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(
                onClick = { viewModel.renameTask(currentTask, taskName) },
                enabled = taskName.trim().isNotBlank() && taskName.trim() != currentTask.name,
                modifier = Modifier.height(56.dp)
            ) { Text("保存") }
        }
        Spacer(Modifier.height(8.dp))
        SectionTitle("采集设置")
        RoutePicker(routeMode) {
            routeMode = it
            saveSettings()
        }
        Text("地图起点", fontWeight = FontWeight.Bold)
        StartCornerPicker(startCorner) {
            startCorner = it
            saveSettings()
        }
        SettingSwitch("拍摄图像", imageCaptureEnabled) {
            imageCaptureEnabled = it
            saveSettings()
        }
        SettingSwitch("连拍", continuous) {
            continuous = it
            saveSettings()
        }
        SettingSwitch("语音播报", voice) {
            voice = it
            saveSettings()
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle("表型配置")
        Text("编辑后点保存表型配置，再开始采集。", color = Muted)
        PhenotypeSpecEditor(specs = specs, onChange = { specs = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { viewModel.saveTaskPhenotypes(currentTask, specs) }, modifier = Modifier.weight(1f)) {
                Text("保存表型配置")
            }
            OutlinedButton(onClick = { specs = currentTask.phenotypeSpecs() }, modifier = Modifier.weight(1f)) {
                Text("恢复当前")
            }
        }
        PrimaryButton(startLabel, Modifier.fillMaxWidth()) { viewModel.startCapture(taskId, false) }
        PrimaryButton(continuousLabel, Modifier.fillMaxWidth()) { viewModel.startCapture(taskId, true) }
        OutlinedButton(onClick = { viewModel.navigate(Screen.Map(taskId)) }, modifier = Modifier.fillMaxWidth()) { Text("小区地图") }
        OutlinedButton(onClick = onPickExcel, modifier = Modifier.fillMaxWidth()) { Text("重新导入 Excel 地图") }
        OutlinedButton(onClick = { viewModel.duplicateTask(taskId) }, modifier = Modifier.fillMaxWidth()) { Text("复制任务") }
        SectionTitle("导出与分享")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { viewModel.shareTaskPackage(taskId, ShareTarget.QQ) }, modifier = Modifier.weight(1f)) {
                Text("QQ")
            }
            OutlinedButton(onClick = { viewModel.shareTaskPackage(taskId, ShareTarget.WECHAT) }, modifier = Modifier.weight(1f)) {
                Text("微信")
            }
            OutlinedButton(onClick = { viewModel.shareTaskPackage(taskId, ShareTarget.QUARK) }, modifier = Modifier.weight(1f)) {
                Text("夸克网盘")
            }
        }
        OutlinedButton(onClick = { viewModel.exportTaskPackage(taskId) }, modifier = Modifier.fillMaxWidth()) { Text("保存到本机") }
        Button(onClick = { viewModel.shareTaskPackage(taskId) }, modifier = Modifier.fillMaxWidth()) { Text("系统分享") }
        TextButton(onClick = { viewModel.navigate(Screen.TaskList) }) { Text("返回任务列表") }
    }
}

@Composable
private fun MapScreen(viewModel: MainViewModel, taskId: String) {
    val task by viewModel.task(taskId).collectAsState(initial = null)
    val plots by viewModel.plots(taskId).collectAsState(initial = emptyList())
    val currentTask = task ?: return Loading("正在读取地图")
    val byCell = plots.associateBy { it.rowIndex to it.columnIndex }
    val rows = maxOf(currentTask.mapRows, plots.maxOfOrNull { it.rowIndex } ?: 1)
    val columns = maxOf(currentTask.mapColumns, plots.maxOfOrNull { it.columnIndex } ?: 1)
    val stats = plots.stats()
    val hasImageCapture = currentTask.imageCaptureEnabled && currentTask.hasImageCapture()
    val startLabel = when {
        hasImageCapture && stats.done == 0 -> "开始采集"
        hasImageCapture -> "继续采集"
        stats.done == 0 -> "开始录入"
        else -> "继续录入"
    }
    val vertical = rememberScrollState()
    val horizontal = rememberScrollState()

    Column(Modifier.fillMaxSize().background(PageBg).padding(14.dp)) {
        Text("小区地图", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(currentTask.name, color = Muted)
        Legend()
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .weight(1f)
                .verticalScroll(vertical)
                .horizontalScroll(horizontal)
        ) {
            Column {
                for (row in 1..rows) {
                    Row {
                        for (column in 1..columns) {
                            val plot = byCell[row to column]
                            MapCell(plot) {
                                if (plot != null && plot.status != STATUS_UNAVAILABLE) {
                                    viewModel.openPlot(taskId, plot.id, false)
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.startCapture(taskId, false) }) { Text(startLabel) }
            OutlinedButton(onClick = { viewModel.navigate(Screen.TaskHome(taskId)) }) { Text("任务首页") }
        }
    }
}

@Composable
private fun CaptureScreen(
    viewModel: MainViewModel,
    taskId: String,
    plotId: String,
    autoLaunch: Boolean,
    onCamera: (TaskEntity, PlotEntity) -> Unit
) {
    val task by viewModel.task(taskId).collectAsState(initial = null)
    val plot by viewModel.plot(plotId).collectAsState(initial = null)
    val currentTask = task ?: return Loading("正在读取任务")
    val currentPlot = plot ?: return Loading("正在读取小区")
    val plots by viewModel.plots(taskId).collectAsState(initial = emptyList())
    val stats = plots.stats()

    LaunchedEffect(currentPlot.id) {
        viewModel.announceNext(currentTask, currentPlot)
    }
    LaunchedEffect(currentPlot.id, autoLaunch) {
        if (autoLaunch) {
            delay(450)
            onCamera(currentTask, currentPlot)
        }
    }

    Page {
        Text(currentTask.name, color = Muted)
        Text("${stats.done}/${stats.total} 完成  ${stats.percent}%", color = Muted)
        Text("表型 ${currentTask.phenotypeSummary()}", color = Muted)
        Spacer(Modifier.height(12.dp))
        Text(currentPlot.displayName, modifier = Modifier.fillMaxWidth(), fontSize = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("第${currentPlot.rowIndex}行，第${currentPlot.columnIndex}列", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Muted)
        currentPlot.plotAlias?.let {
            Text("别名：$it", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Muted)
        }
        val summary = currentPlot.phenotypeSummary(currentTask.phenotypeSpecs())
        if (summary.isNotBlank()) {
            Text(summary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Muted, maxLines = 2)
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("拍照", Modifier.fillMaxWidth().height(76.dp), fontSize = 24.sp) {
            onCamera(currentTask, currentPlot)
        }
        if (viewModel.continuousSession) {
            OutlinedButton(onClick = { viewModel.pauseContinuous(taskId, plotId) }, modifier = Modifier.fillMaxWidth()) {
                Text("暂停连拍")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { viewModel.skipPlot(currentTask, currentPlot) }, modifier = Modifier.weight(1f)) { Text("跳过") }
            OutlinedButton(onClick = { viewModel.startCapture(taskId, false) }, modifier = Modifier.weight(1f)) { Text("下一张") }
            OutlinedButton(onClick = { viewModel.navigate(Screen.Map(taskId)) }, modifier = Modifier.weight(1f)) { Text("地图") }
        }
        TextButton(onClick = { viewModel.navigate(Screen.TaskHome(taskId)) }) { Text("任务首页") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RatingScreen(
    viewModel: MainViewModel,
    taskId: String,
    plotId: String,
    fromCapture: Boolean,
    onCamera: (TaskEntity, PlotEntity) -> Unit
) {
    val task by viewModel.task(taskId).collectAsState(initial = null)
    val plot by viewModel.plot(plotId).collectAsState(initial = null)
    val currentTask = task ?: return Loading("正在读取任务")
    val currentPlot = plot ?: return Loading("正在读取小区")
    val allSpecs = currentTask.phenotypeSpecs()
    val quickSpecs = allSpecs.filter { it.quickEntry }.sortedBy { it.displayLabel() }
    val extraSpecs = allSpecs.filterNot { it.quickEntry }.sortedBy { it.displayLabel() }
    var values by remember(currentPlot.id) { mutableStateOf<Map<String, String>>(currentPlot.phenotypeValues()) }

    LaunchedEffect(currentPlot.id) {
        if (!fromCapture) {
            viewModel.announceNext(currentTask, currentPlot)
        }
    }

    PageScrollable {
        Text(currentPlot.displayName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(if (fromCapture) "图片已保存，请录入表型" else "不拍照，直接录入表型", color = Muted)
        Text(currentTask.phenotypeSummary(), color = Muted)
        Spacer(Modifier.height(12.dp))
        if (quickSpecs.isNotEmpty()) {
            SectionTitle("快评字段")
            quickSpecs.forEach { spec ->
                PhenotypeValueField(
                    spec = spec,
                    value = values[spec.id].orEmpty(),
                    onValueChange = { newValue ->
                        values = values.toMutableMap().apply { put(spec.id, newValue) }
                    }
                )
            }
        } else {
            Text("当前未设置快评字段，下面直接录入表型。", color = Muted)
        }
        if (extraSpecs.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            SectionTitle(if (quickSpecs.isEmpty()) "表型录入" else "其他表型")
            extraSpecs.forEach { spec ->
                PhenotypeValueField(
                    spec = spec,
                    value = values[spec.id].orEmpty(),
                    onValueChange = { newValue ->
                        values = values.toMutableMap().apply { put(spec.id, newValue) }
                    }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        PrimaryButton("保存并进入下一张", Modifier.fillMaxWidth()) {
            viewModel.saveAssessment(currentTask, currentPlot, values)
        }
        if (fromCapture) {
            OutlinedButton(
                onClick = { onCamera(currentTask, currentPlot) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("再拍一张本小区") }
            OutlinedButton(
                onClick = { viewModel.navigate(Screen.Capture(taskId, plotId, false)) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("返回拍照页") }
        } else {
            OutlinedButton(onClick = { viewModel.navigate(Screen.TaskHome(taskId)) }, modifier = Modifier.fillMaxWidth()) { Text("返回任务首页") }
        }
        OutlinedButton(onClick = { viewModel.skipPlot(currentTask, currentPlot) }, modifier = Modifier.fillMaxWidth()) { Text("跳过此小区") }
    }
}

@Composable
private fun RoutePicker(routeMode: String, onChange: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        val snakeSelected = routeMode == ROUTE_SNAKE
        Button(
            onClick = { onChange(ROUTE_SNAKE) },
            colors = if (snakeSelected) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
            modifier = Modifier.weight(1f)
        ) { Text("S形路线") }
        Button(
            onClick = { onChange(ROUTE_COLUMN) },
            colors = if (!snakeSelected) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
            modifier = Modifier.weight(1f)
        ) { Text("按列顺序") }
    }
}

@Composable
private fun StartCornerPicker(startCorner: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CornerButton(START_TOP_LEFT, startCorner, onChange, Modifier.weight(1f))
            CornerButton(START_TOP_RIGHT, startCorner, onChange, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            CornerButton(START_BOTTOM_LEFT, startCorner, onChange, Modifier.weight(1f))
            CornerButton(START_BOTTOM_RIGHT, startCorner, onChange, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CornerButton(
    corner: String,
    selectedCorner: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = corner == selectedCorner
    Button(
        onClick = { onChange(corner) },
        colors = if (selected) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
        modifier = modifier
    ) { Text(corner.startCornerLabel()) }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhenotypeSpecEditor(specs: List<PhenotypeSpec>, onChange: (List<PhenotypeSpec>) -> Unit) {
    val currentSpecs = if (specs.isEmpty()) defaultPhenotypeSpecs() else specs
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        currentSpecs.forEachIndexed { index, spec ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("表型 ${index + 1}", fontWeight = FontWeight.Bold)
                        TextButton(
                            onClick = {
                                val next = currentSpecs.toMutableList()
                                if (next.size > 1) {
                                    next.removeAll { it.id == spec.id }
                                    onChange(next.ifEmpty { defaultPhenotypeSpecs() })
                                }
                            },
                            enabled = currentSpecs.size > 1
                        ) { Text("删除") }
                    }
                    OutlinedTextField(
                        value = spec.category,
                        onValueChange = { value -> onChange(currentSpecs.map { if (it.id == spec.id) it.copy(category = value) else it }) },
                        label = { Text("类别") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = spec.name,
                        onValueChange = { value -> onChange(currentSpecs.map { if (it.id == spec.id) it.copy(name = value) else it }) },
                        label = { Text("字段") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = spec.unit,
                        onValueChange = { value -> onChange(currentSpecs.map { if (it.id == spec.id) it.copy(unit = value) else it }) },
                        label = { Text("单位") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = spec.options,
                        onValueChange = { value -> onChange(currentSpecs.map { if (it.id == spec.id) it.copy(options = value) else it }) },
                        label = { Text("选项，逗号分隔") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    SettingSwitch("加入快评", spec.quickEntry) { checked ->
                        onChange(currentSpecs.map { item -> if (item.id == spec.id) item.copy(quickEntry = checked) else item })
                    }
                    SettingSwitch("拍摄图像", spec.captureImage) { checked ->
                        onChange(currentSpecs.map { item -> if (item.id == spec.id) item.copy(captureImage = checked) else item })
                    }
                }
            }
        }
        OutlinedButton(
            onClick = {
                onChange(
                    currentSpecs + PhenotypeSpec(
                        category = "表型",
                        name = "新字段",
                        unit = "",
                        quickEntry = true,
                        captureImage = true,
                        options = ""
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("添加表型") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhenotypeValueField(
    spec: PhenotypeSpec,
    value: String,
    onValueChange: (String) -> Unit
) {
    val options = spec.options
        .replace('，', ',')
        .replace('；', ',')
        .split(',', ';')
        .map { it.trim() }
        .filter { it.isNotBlank() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(spec.displayLabel(), fontWeight = FontWeight.Bold)
            Text(spec.detailLabel(), color = Muted, fontSize = 13.sp)
            if (options.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { option ->
                        val selected = value == option
                        Button(
                            onClick = { onValueChange(option) },
                            colors = if (selected) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                            modifier = Modifier.height(44.dp)
                        ) { Text(option) }
                    }
                }
                if (value.isNotBlank() && value !in options) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = onValueChange,
                        label = { Text(if (spec.unit.isBlank()) "其他值" else "其他值（${spec.unit}）") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            } else {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    label = { Text(if (spec.unit.isBlank()) "填写数值" else "填写数值（${spec.unit}）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
    }
}

@Composable
private fun MapCell(plot: PlotEntity?, onClick: () -> Unit) {
    val background = when (plot?.status) {
        STATUS_COMPLETED -> Color(0xFFDFF2E5)
        STATUS_PHOTOGRAPHED -> Color(0xFFD6E9FF)
        STATUS_SKIPPED -> Color(0xFFFFE7AA)
        STATUS_UNAVAILABLE -> Color(0xFFC8CEC8)
        null -> PageBg
        else -> Color(0xFFE8EBE6)
    }
    Box(
        modifier = Modifier
            .padding(3.dp)
            .size(86.dp, 52.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .border(1.dp, Color(0xFFD5DBD3), RoundedCornerShape(6.dp))
            .clickable(enabled = plot != null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            plot?.displayName.orEmpty(),
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(4.dp)
        )
    }
}

@Composable
private fun Legend() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LegendItem("未完成", Color(0xFFE8EBE6))
        LegendItem("已拍", Color(0xFFD6E9FF))
        LegendItem("完成", Color(0xFFDFF2E5))
        LegendItem("缺失", Color(0xFFC8CEC8))
    }
}

@Composable
private fun LegendItem(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(14.dp).background(color, RoundedCornerShape(3.dp)))
        Spacer(Modifier.width(4.dp))
        Text(text, fontSize = 12.sp, color = Muted)
    }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(PageBg).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun PageScrollable(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(PageBg).verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
private fun PrimaryButton(text: String, modifier: Modifier = Modifier, fontSize: androidx.compose.ui.unit.TextUnit = 16.sp, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier.height(52.dp), shape = RoundedCornerShape(8.dp)) {
        Text(text, fontSize = fontSize)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
}

@Composable
private fun EmptyText(text: String) {
    Box(Modifier.fillMaxWidth().padding(top = 42.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Muted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Loading(text: String) {
    Box(Modifier.fillMaxSize().background(PageBg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(10.dp))
            Text(text, color = Muted)
        }
    }
}

@Composable
private fun BusyOverlay(text: String) {
    Box(Modifier.fillMaxSize().background(Color(0xAAFFFFFF)), contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(8.dp), tonalElevation = 4.dp) {
            Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text(text, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private val PageBg = Color(0xFFF7F8F5)
private val Muted = Color(0xFF68736B)

private fun Boolean.onOff(): String = if (this) "开" else "关"

private fun String.routeLabel(): String = if (this == ROUTE_COLUMN) "按列顺序" else "S形路线"
