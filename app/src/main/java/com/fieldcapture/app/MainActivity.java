package com.fieldcapture.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class MainActivity extends Activity implements TextToSpeech.OnInitListener {
    private static final int REQUEST_PICK_EXCEL = 101;
    private static final int REQUEST_CAPTURE_IMAGE = 102;

    private static final int COLOR_BG = Color.rgb(247, 248, 245);
    private static final int COLOR_SURFACE = Color.WHITE;
    private static final int COLOR_TEXT = Color.rgb(31, 43, 36);
    private static final int COLOR_MUTED = Color.rgb(98, 111, 103);
    private static final int COLOR_GREEN = Color.rgb(47, 125, 81);
    private static final int COLOR_GREEN_SOFT = Color.rgb(219, 240, 226);
    private static final int COLOR_GRAY = Color.rgb(232, 235, 230);
    private static final int COLOR_BLUE = Color.rgb(204, 226, 248);
    private static final int COLOR_YELLOW = Color.rgb(252, 229, 178);
    private static final int COLOR_DARK_GRAY = Color.rgb(196, 201, 196);

    private AppDatabase db;
    private TextToSpeech tts;
    private boolean ttsReady;

    private String importingTaskId;
    private String activeTaskId;
    private String activePlotId;
    private File pendingPhotoFile;
    private boolean continuousSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = new AppDatabase(this);
        tts = new TextToSpeech(this, this);
        getWindow().setStatusBarColor(COLOR_BG);
        showTaskList();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        db.close();
        super.onDestroy();
    }

    @Override
    public void onInit(int status) {
        ttsReady = status == TextToSpeech.SUCCESS;
        if (ttsReady) {
            tts.setLanguage(Locale.CHINA);
            tts.setSpeechRate(1.05f);
        }
    }

    @Override
    public void onBackPressed() {
        continuousSession = false;
        if (activeTaskId != null) {
            showTaskHome(activeTaskId);
        } else {
            showTaskList();
        }
    }

    private void showTaskList() {
        activeTaskId = null;
        activePlotId = null;
        continuousSession = false;

        LinearLayout content = page();
        TextView title = title("田间图像采集");
        content.addView(title);
        content.addView(subtitle("导入 Excel 地图，按路线拍原图；可连拍，也可边拍边评。"));
        content.addView(primaryButton("新建任务", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCreateTask();
            }
        }));

        List<Models.Task> tasks = db.getTasks();
        if (tasks.isEmpty()) {
            TextView empty = paragraph("还没有任务。先新建一个任务，然后直接选择你的田间地图 Excel。");
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(32), 0, 0);
            content.addView(empty);
        } else {
            for (final Models.Task task : tasks) {
                content.addView(taskCard(task));
            }
        }
        setContentView(scroll(content));
    }

    private View taskCard(final Models.Task task) {
        Models.Stats stats = db.getStats(task.id);
        LinearLayout card = card();
        TextView name = heading(task.name);
        card.addView(name);
        card.addView(smallText(progressText(stats) + "  ·  " + routeLabel(task.routeMode)));
        card.addView(smallText("快评 " + onOff(task.quickRatingEnabled)
                + "  ·  连拍 " + onOff(task.continuousCaptureEnabled)
                + "  ·  语音 " + onOff(task.voiceAnnounceEnabled)));

        LinearLayout actions = horizontal();
        actions.addView(secondaryButton("打开", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTaskHome(task.id);
            }
        }));
        actions.addView(secondaryButton("继续拍摄", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startCapture(task.id, false);
            }
        }));
        card.addView(actions);
        return card;
    }

    private void showCreateTask() {
        activeTaskId = null;
        LinearLayout content = page();
        content.addView(title("新建任务"));
        content.addView(subtitle("默认按田间地图矩阵导入，不需要整理成长表。"));

        final EditText nameInput = input("任务名称", "例如：2026玉米南繁病害调查");
        final EditText fieldInput = input("快评字段名", "病害等级");
        fieldInput.setText("病害等级");
        final EditText optionsInput = input("等级选项", "0,1,2,3,4,5");
        optionsInput.setText("0,1,2,3,4,5");

        final Spinner routeSpinner = new Spinner(this);
        ArrayAdapter<String> routeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{"S形路线", "按列顺序"});
        routeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        routeSpinner.setAdapter(routeAdapter);

        final Switch quickSwitch = switchView("拍照后快速勾选等级", false);
        final Switch continuousSwitch = switchView("关闭快评时启用连拍", true);
        final Switch voiceSwitch = switchView("播报下一个小区名称", true);

        quickSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    continuousSwitch.setChecked(false);
                }
            }
        });
        continuousSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    quickSwitch.setChecked(false);
                }
            }
        });

        content.addView(nameInput);
        content.addView(label("采集路线"));
        content.addView(routeSpinner);
        content.addView(quickSwitch);
        content.addView(continuousSwitch);
        content.addView(voiceSwitch);
        content.addView(fieldInput);
        content.addView(optionsInput);

        content.addView(primaryButton("创建并导入 Excel 地图", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = nameInput.getText().toString().trim();
                if (name.isEmpty()) {
                    toast("请先填写任务名称");
                    return;
                }
                Models.Task task = new Models.Task();
                task.id = UUID.randomUUID().toString();
                task.name = name;
                task.createdAt = nowIso();
                task.updatedAt = task.createdAt;
                task.routeMode = routeSpinner.getSelectedItemPosition() == 0 ? Models.ROUTE_SNAKE : Models.ROUTE_COLUMN;
                task.quickRatingEnabled = quickSwitch.isChecked();
                task.continuousCaptureEnabled = continuousSwitch.isChecked();
                task.voiceAnnounceEnabled = voiceSwitch.isChecked();
                task.ratingFieldName = nonEmpty(fieldInput.getText().toString(), "病害等级");
                task.ratingOptions = nonEmpty(optionsInput.getText().toString(), "0,1,2,3,4,5");
                task.mapRows = 0;
                task.mapColumns = 0;
                db.createTask(task);
                pickExcel(task.id);
            }
        }));
        content.addView(secondaryButton("返回任务列表", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTaskList();
            }
        }));
        setContentView(scroll(content));
    }

    private void showTaskHome(final String taskId) {
        activeTaskId = taskId;
        activePlotId = null;
        continuousSession = false;
        final Models.Task task = db.getTask(taskId);
        if (task == null) {
            showTaskList();
            return;
        }

        LinearLayout content = page();
        content.addView(title(task.name));
        final Models.Stats stats = db.getStats(taskId);
        content.addView(subtitle(progressText(stats) + "  ·  地图 " + task.mapRows + " 行 x " + task.mapColumns + " 列"));

        LinearLayout settings = card();
        settings.addView(heading("采集设置"));
        settings.addView(smallText(routeLabel(task.routeMode)));
        final Switch quickSwitch = switchView("快速勾选", task.quickRatingEnabled);
        final Switch continuousSwitch = switchView("连拍", task.continuousCaptureEnabled);
        final Switch voiceSwitch = switchView("语音播报", task.voiceAnnounceEnabled);
        settings.addView(quickSwitch);
        settings.addView(continuousSwitch);
        settings.addView(voiceSwitch);
        CompoundButton.OnCheckedChangeListener settingsListener = new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                Models.Task latest = db.getTask(taskId);
                if (latest == null) {
                    return;
                }
                latest.quickRatingEnabled = quickSwitch.isChecked();
                latest.continuousCaptureEnabled = continuousSwitch.isChecked();
                latest.voiceAnnounceEnabled = voiceSwitch.isChecked();
                if (latest.quickRatingEnabled && latest.continuousCaptureEnabled) {
                    if (buttonView == quickSwitch) {
                        latest.continuousCaptureEnabled = false;
                        continuousSwitch.setChecked(false);
                    } else {
                        latest.quickRatingEnabled = false;
                        quickSwitch.setChecked(false);
                    }
                }
                latest.updatedAt = nowIso();
                db.updateTaskSettings(latest);
            }
        };
        quickSwitch.setOnCheckedChangeListener(settingsListener);
        continuousSwitch.setOnCheckedChangeListener(settingsListener);
        voiceSwitch.setOnCheckedChangeListener(settingsListener);
        content.addView(settings);

        LinearLayout actions = card();
        actions.addView(primaryButton("继续采集", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startCapture(taskId, false);
            }
        }));
        actions.addView(primaryButton("开始连拍", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startCapture(taskId, true);
            }
        }));
        actions.addView(secondaryButton("小区地图", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMap(taskId);
            }
        }));
        actions.addView(secondaryButton("重新导入 Excel 地图", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickExcel(taskId);
            }
        }));
        actions.addView(secondaryButton("导出 CSV 记录", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportTask(taskId);
            }
        }));
        content.addView(actions);
        content.addView(secondaryButton("返回任务列表", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTaskList();
            }
        }));
        setContentView(scroll(content));
    }

    private void pickExcel(String taskId) {
        importingTaskId = taskId;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQUEST_PICK_EXCEL);
        } catch (ActivityNotFoundException e) {
            toast("没有找到文件选择器");
        }
    }

    private void showImporting() {
        LinearLayout content = page();
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.addView(title("正在导入 Excel"));
        ProgressBar progressBar = new ProgressBar(this);
        content.addView(progressBar);
        content.addView(subtitle("正在解析地图、识别缺失位置并生成采集路线。"));
        setContentView(content);
    }

    private void importExcel(final String taskId, final Uri uri) {
        final Models.Task task = db.getTask(taskId);
        if (task == null) {
            return;
        }
        showImporting();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final XlsxMapImporter.ImportResult result = XlsxMapImporter.importMap(MainActivity.this, uri, taskId, task.routeMode);
                    db.replacePlots(taskId, result.plots);
                    db.updateTaskMapSize(taskId, result.rows, result.columns, nowIso());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            String message = "导入 " + result.plots.size() + " 个位置";
                            if (result.unavailableCount > 0) {
                                message += "，缺失 " + result.unavailableCount;
                            }
                            if (result.duplicateNameCount > 0) {
                                message += "，有重复名称";
                            }
                            toast(message);
                            showTaskHome(taskId);
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast("导入失败：" + e.getMessage());
                            showTaskHome(taskId);
                        }
                    });
                }
            }
        }).start();
    }

    private void startCapture(String taskId, boolean asContinuous) {
        Models.Task task = db.getTask(taskId);
        if (task == null) {
            return;
        }
        Models.Plot first = db.getFirstTodoPlot(taskId);
        if (first == null) {
            toast("没有待采集小区");
            speak(task, "已完成全部小区");
            showTaskHome(taskId);
            return;
        }
        continuousSession = asContinuous && task.continuousCaptureEnabled && !task.quickRatingEnabled;
        showCapture(taskId, first.id, continuousSession);
    }

    private void showCapture(final String taskId, final String plotId, final boolean autoLaunch) {
        activeTaskId = taskId;
        activePlotId = plotId;
        final Models.Task task = db.getTask(taskId);
        final Models.Plot plot = db.getPlot(plotId);
        if (task == null || plot == null) {
            showTaskHome(taskId);
            return;
        }
        if (Models.STATUS_UNAVAILABLE.equals(plot.status)) {
            toast("该位置标记为缺失，不进入拍摄");
            showMap(taskId);
            return;
        }

        Models.Stats stats = db.getStats(taskId);
        LinearLayout content = page();
        content.addView(subtitle(task.name + "  ·  " + progressText(stats)));
        TextView name = title(plot.displayName());
        name.setGravity(Gravity.CENTER_HORIZONTAL);
        content.addView(name);
        content.addView(centerText("第 " + plot.rowIndex + " 行，第 " + plot.columnIndex + " 列"));
        if (plot.plotAlias != null) {
            content.addView(centerText("别名：" + plot.plotAlias));
        }
        if (plot.rating != null) {
            content.addView(centerText(task.ratingFieldName + "：" + plot.rating));
        }

        Button capture = primaryButton("拍照", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchCamera(task, plot);
            }
        });
        capture.setTextSize(24);
        content.addView(capture, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(72)));

        if (continuousSession) {
            content.addView(secondaryButton("暂停连拍", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    continuousSession = false;
                    toast("已暂停连拍");
                    showCapture(taskId, plotId, false);
                }
            }));
        }

        LinearLayout row = horizontal();
        row.addView(secondaryButton("跳过", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                db.updatePlotStatus(plot.id, Models.STATUS_SKIPPED);
                advanceAfterPlot(task, plot, false);
            }
        }));
        row.addView(secondaryButton("下一个", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                advanceAfterPlot(task, plot, false);
            }
        }));
        row.addView(secondaryButton("地图", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                continuousSession = false;
                showMap(taskId);
            }
        }));
        content.addView(row);

        content.addView(secondaryButton("任务首页", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                continuousSession = false;
                showTaskHome(taskId);
            }
        }));

        setContentView(scroll(content));
        speak(task, "下一个：" + speechName(plot));
        if (autoLaunch) {
            capture.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (continuousSession && plotId.equals(activePlotId)) {
                        launchCamera(task, plot);
                    }
                }
            }, 450);
        }
    }

    private void launchCamera(Models.Task task, Models.Plot plot) {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) == null) {
            toast("没有找到可用的系统相机");
            return;
        }
        File photoFile;
        try {
            photoFile = createImageFile(task, plot);
        } catch (Exception e) {
            toast("创建图片文件失败：" + e.getMessage());
            return;
        }
        pendingPhotoFile = photoFile;
        activeTaskId = task.id;
        activePlotId = plot.id;
        Uri outputUri = ImageFileProvider.uriForFile(photoFile);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, outputUri);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        List<ResolveInfo> cameraApps = getPackageManager().queryIntentActivities(intent, 0);
        for (ResolveInfo info : cameraApps) {
            grantUriPermission(info.activityInfo.packageName, outputUri,
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        try {
            startActivityForResult(intent, REQUEST_CAPTURE_IMAGE);
        } catch (ActivityNotFoundException e) {
            toast("没有找到可用的系统相机");
        }
    }

    private void handleCaptureResult(boolean ok) {
        final Models.Task task = activeTaskId == null ? null : db.getTask(activeTaskId);
        final Models.Plot plot = activePlotId == null ? null : db.getPlot(activePlotId);
        if (task == null || plot == null) {
            showTaskList();
            return;
        }
        if (!ok) {
            continuousSession = false;
            toast("已取消拍照");
            showCapture(task.id, plot.id, false);
            return;
        }
        if (pendingPhotoFile == null || !pendingPhotoFile.exists() || pendingPhotoFile.length() == 0) {
            continuousSession = false;
            toast("相机未返回有效原图，请重试");
            showCapture(task.id, plot.id, false);
            return;
        }

        Models.Photo photo = new Models.Photo();
        photo.id = UUID.randomUUID().toString();
        photo.taskId = task.id;
        photo.plotId = plot.id;
        photo.originalPath = pendingPhotoFile.getAbsolutePath();
        photo.filename = pendingPhotoFile.getName();
        photo.capturedAt = nowIso();
        photo.fileSize = pendingPhotoFile.length();
        photo.mimeType = "image/jpeg";
        photo.primary = db.getPhotoCount(plot.id) == 0;
        db.insertPhoto(photo);

        if (task.quickRatingEnabled) {
            db.updatePlotStatus(plot.id, Models.STATUS_PHOTOGRAPHED);
            showRatingPanel(task.id, plot.id);
        } else {
            db.updatePlotStatus(plot.id, Models.STATUS_COMPLETED);
            advanceAfterPlot(task, plot, continuousSession);
        }
    }

    private void showRatingPanel(final String taskId, final String plotId) {
        final Models.Task task = db.getTask(taskId);
        final Models.Plot plot = db.getPlot(plotId);
        if (task == null || plot == null) {
            showTaskHome(taskId);
            return;
        }
        LinearLayout content = page();
        content.addView(title(plot.displayName()));
        content.addView(subtitle("图片已保存，快速选择" + task.ratingFieldName));

        LinearLayout options = new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        String[] values = parseOptions(task.ratingOptions);
        for (final String value : values) {
            Button option = primaryButton(value, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    db.updatePlotRating(plot.id, value, Models.STATUS_COMPLETED);
                    advanceAfterPlot(task, plot, false);
                }
            });
            option.setTextSize(22);
            options.addView(option, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));
        }
        content.addView(options);
        content.addView(secondaryButton("再拍一张", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCapture(taskId, plotId, false);
            }
        }));
        content.addView(secondaryButton("不评，进入下一个", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                db.updatePlotStatus(plot.id, Models.STATUS_COMPLETED);
                advanceAfterPlot(task, plot, false);
            }
        }));
        setContentView(scroll(content));
    }

    private void advanceAfterPlot(Models.Task task, Models.Plot plot, boolean keepContinuous) {
        Models.Plot next = db.getNextTodoPlot(task.id, plot.sortOrder);
        if (next == null || next.id.equals(plot.id)) {
            continuousSession = false;
            speak(task, "已完成全部小区");
            toast("已完成全部小区");
            showTaskHome(task.id);
            return;
        }
        continuousSession = keepContinuous && task.continuousCaptureEnabled && !task.quickRatingEnabled;
        showCapture(task.id, next.id, continuousSession);
    }

    private void showMap(final String taskId) {
        activeTaskId = taskId;
        activePlotId = null;
        continuousSession = false;
        final Models.Task task = db.getTask(taskId);
        if (task == null) {
            showTaskList();
            return;
        }
        List<Models.Plot> plots = db.getPlotsForTask(taskId);
        HashMap<String, Models.Plot> byCell = new HashMap<>();
        int rows = Math.max(task.mapRows, 1);
        int columns = Math.max(task.mapColumns, 1);
        for (Models.Plot plot : plots) {
            byCell.put(plot.rowIndex + ":" + plot.columnIndex, plot);
            rows = Math.max(rows, plot.rowIndex);
            columns = Math.max(columns, plot.columnIndex);
        }

        LinearLayout content = page();
        content.addView(title("小区地图"));
        content.addView(subtitle(task.name));
        content.addView(statusLegend());

        TableLayout table = new TableLayout(this);
        table.setShrinkAllColumns(false);
        table.setStretchAllColumns(false);
        for (int r = 1; r <= rows; r++) {
            TableRow row = new TableRow(this);
            for (int c = 1; c <= columns; c++) {
                final Models.Plot plot = byCell.get(r + ":" + c);
                TextView cell;
                if (plot == null) {
                    cell = mapCell("", COLOR_BG, null);
                } else {
                    cell = mapCell(plot.displayName(), statusColor(plot.status), new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (Models.STATUS_UNAVAILABLE.equals(plot.status)) {
                                toast("该位置为缺失");
                            } else {
                                showCapture(taskId, plot.id, false);
                            }
                        }
                    });
                }
                row.addView(cell);
            }
            table.addView(row);
        }

        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.addView(table);
        ScrollView vertical = new ScrollView(this);
        vertical.addView(horizontal);
        content.addView(vertical, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout actions = horizontal();
        actions.addView(secondaryButton("继续采集", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startCapture(taskId, false);
            }
        }));
        actions.addView(secondaryButton("任务首页", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTaskHome(taskId);
            }
        }));
        content.addView(actions);
        setContentView(content);
    }

    private View statusLegend() {
        LinearLayout legend = horizontal();
        legend.addView(smallText("未完成"));
        legend.addView(colorChip(COLOR_GRAY));
        legend.addView(smallText("已拍"));
        legend.addView(colorChip(COLOR_BLUE));
        legend.addView(smallText("完成"));
        legend.addView(colorChip(COLOR_GREEN_SOFT));
        legend.addView(smallText("缺失"));
        legend.addView(colorChip(COLOR_DARK_GRAY));
        return legend;
    }

    private TextView mapCell(String text, int color, View.OnClickListener listener) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(COLOR_TEXT);
        view.setTextSize(13);
        view.setGravity(Gravity.CENTER);
        view.setSingleLine(false);
        view.setMaxLines(2);
        view.setPadding(dp(4), dp(3), dp(4), dp(3));
        view.setBackground(round(color, dp(6), Color.rgb(210, 216, 210)));
        TableRow.LayoutParams params = new TableRow.LayoutParams(dp(86), dp(52));
        params.setMargins(dp(3), dp(3), dp(3), dp(3));
        view.setLayoutParams(params);
        if (listener != null) {
            view.setOnClickListener(listener);
        }
        return view;
    }

    private View colorChip(int color) {
        TextView chip = new TextView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(18), dp(18));
        params.setMargins(dp(4), 0, dp(10), 0);
        chip.setLayoutParams(params);
        chip.setBackground(round(color, dp(4), Color.TRANSPARENT));
        return chip;
    }

    private int statusColor(String status) {
        if (Models.STATUS_COMPLETED.equals(status)) {
            return COLOR_GREEN_SOFT;
        }
        if (Models.STATUS_PHOTOGRAPHED.equals(status)) {
            return COLOR_BLUE;
        }
        if (Models.STATUS_SKIPPED.equals(status)) {
            return COLOR_YELLOW;
        }
        if (Models.STATUS_UNAVAILABLE.equals(status)) {
            return COLOR_DARK_GRAY;
        }
        return COLOR_GRAY;
    }

    private void exportTask(String taskId) {
        Models.Task task = db.getTask(taskId);
        if (task == null) {
            return;
        }
        try {
            File exportRoot = new File(getExternalFilesDir(null), "exports");
            File exportDir = new File(exportRoot, safeFileName(task.name) + "_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(new Date()));
            if (!exportDir.exists() && !exportDir.mkdirs()) {
                throw new IllegalStateException("无法创建导出目录");
            }
            File records = new File(exportDir, "records.csv");
            writeRecordsCsv(task, records);
            File map = new File(exportDir, "map_status.csv");
            writeMapCsv(task, map);
            toast("已导出：" + exportDir.getAbsolutePath());
        } catch (Exception e) {
            toast("导出失败：" + e.getMessage());
        }
    }

    private void writeRecordsCsv(Models.Task task, File file) throws Exception {
        List<Models.Plot> plots = db.getPlotsForTask(task.id);
        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writer.write("task_name,plot_id,plot_name,plot_alias,row,column,excel_row,excel_column,status,photo_count,photo_files,rating_field,rating\n");
            for (Models.Plot plot : plots) {
                List<Models.Photo> photos = db.getPhotosForPlot(plot.id);
                ArrayList<String> photoNames = new ArrayList<>();
                for (Models.Photo photo : photos) {
                    photoNames.add(photo.filename);
                }
                writer.write(csv(task.name) + "," + csv(plot.plotId) + "," + csv(plot.plotName) + "," + csv(plot.plotAlias)
                        + "," + plot.rowIndex + "," + plot.columnIndex
                        + "," + plot.excelRow + "," + plot.excelColumn
                        + "," + csv(plot.status)
                        + "," + photos.size()
                        + "," + csv(join(photoNames, ";"))
                        + "," + csv(task.ratingFieldName)
                        + "," + csv(plot.rating) + "\n");
            }
        }
    }

    private void writeMapCsv(Models.Task task, File file) throws Exception {
        List<Models.Plot> plots = db.getPlotsForTask(task.id);
        HashMap<String, Models.Plot> byCell = new HashMap<>();
        int rows = Math.max(task.mapRows, 1);
        int columns = Math.max(task.mapColumns, 1);
        for (Models.Plot plot : plots) {
            byCell.put(plot.rowIndex + ":" + plot.columnIndex, plot);
            rows = Math.max(rows, plot.rowIndex);
            columns = Math.max(columns, plot.columnIndex);
        }
        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            for (int r = 1; r <= rows; r++) {
                for (int c = 1; c <= columns; c++) {
                    if (c > 1) {
                        writer.write(",");
                    }
                    Models.Plot plot = byCell.get(r + ":" + c);
                    if (plot == null) {
                        writer.write("");
                    } else {
                        writer.write(csv(plot.displayName() + "[" + statusLabel(plot.status) + "]"));
                    }
                }
                writer.write("\n");
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_EXCEL) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null && importingTaskId != null) {
                final Uri uri = data.getData();
                int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
                try {
                    getContentResolver().takePersistableUriPermission(uri, flags);
                } catch (Exception ignored) {
                }
                importExcel(importingTaskId, uri);
            } else if (importingTaskId != null) {
                toast("已取消导入");
                showTaskHome(importingTaskId);
            }
            importingTaskId = null;
        } else if (requestCode == REQUEST_CAPTURE_IMAGE) {
            handleCaptureResult(resultCode == RESULT_OK);
        }
    }

    private File createImageFile(Models.Task task, Models.Plot plot) throws Exception {
        File root = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (root == null) {
            root = getFilesDir();
        }
        File dir = new File(root, "tasks" + File.separator + task.id + File.separator + "images" + File.separator + "originals");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("无法创建图片目录");
        }
        String date = new SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(new Date());
        boolean duplicateName = db.getPlotNameCount(task.id, plot.plotName) > 1;
        String base = date + "_" + safeFileName(task.name) + "_" + safeFileName(plot.displayName());
        if (duplicateName) {
            base += "_R" + two(plot.rowIndex) + "_C" + two(plot.columnIndex);
        }
        int next = db.getPhotoCount(plot.id) + 1;
        if (next > 1) {
            base += "_" + two(next);
        }
        File file = new File(dir, base + ".jpg");
        int guard = next + 1;
        while (file.exists()) {
            file = new File(dir, base + "_" + two(guard++) + ".jpg");
        }
        return file;
    }

    private void speak(Models.Task task, String text) {
        if (task == null || !task.voiceAnnounceEnabled || !ttsReady || text == null || text.trim().isEmpty()) {
            return;
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "field-capture-" + System.currentTimeMillis());
    }

    private String speechName(Models.Plot plot) {
        if (plot.plotAlias != null && !plot.plotAlias.trim().isEmpty()) {
            return plot.plotId + "，" + plot.plotAlias;
        }
        return plot.displayName();
    }

    private String[] parseOptions(String raw) {
        String normalized = raw == null ? "" : raw.replace('，', ',').replace(';', ',').replace('；', ',');
        String[] parts = normalized.split(",");
        ArrayList<String> values = new ArrayList<>();
        for (String part : parts) {
            String value = part.trim();
            if (!value.isEmpty()) {
                values.add(value);
            }
        }
        if (values.isEmpty()) {
            values.add("0");
            values.add("1");
            values.add("2");
            values.add("3");
            values.add("4");
            values.add("5");
        }
        return values.toArray(new String[0]);
    }

    private String progressText(Models.Stats stats) {
        int done = stats.completed + stats.skipped;
        int total = Math.max(stats.total, 0);
        int percent = total == 0 ? 0 : Math.round(done * 100f / total);
        return done + "/" + total + " 完成  " + percent + "%";
    }

    private String routeLabel(String routeMode) {
        return Models.ROUTE_COLUMN.equals(routeMode) ? "按列顺序" : "S形路线";
    }

    private String onOff(boolean value) {
        return value ? "开" : "关";
    }

    private String statusLabel(String status) {
        if (Models.STATUS_COMPLETED.equals(status)) {
            return "完成";
        }
        if (Models.STATUS_PHOTOGRAPHED.equals(status)) {
            return "已拍";
        }
        if (Models.STATUS_SKIPPED.equals(status)) {
            return "跳过";
        }
        if (Models.STATUS_UNAVAILABLE.equals(status)) {
            return "缺失";
        }
        return "未完成";
    }

    private String nonEmpty(String value, String fallback) {
        String trimmed = value == null ? "" : value.trim();
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private String nowIso() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date());
    }

    private String two(int value) {
        return String.format(Locale.ROOT, "%02d", value);
    }

    private String safeFileName(String raw) {
        String value = raw == null ? "未命名" : raw.trim();
        value = value.replace('（', '_').replace('）', '_').replace('(', '_').replace(')', '_');
        value = value.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        value = value.replaceAll("_+", "_");
        while (value.startsWith("_")) {
            value = value.substring(1);
        }
        while (value.endsWith("_")) {
            value = value.substring(0, value.length() - 1);
        }
        if (value.isEmpty()) {
            value = "未命名";
        }
        return value.length() > 80 ? value.substring(0, 80) : value;
    }

    private String csv(String raw) {
        if (raw == null) {
            return "";
        }
        return "\"" + raw.replace("\"", "\"\"") + "\"";
    }

    private String join(List<String> values, String separator) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                builder.append(separator);
            }
            builder.append(values.get(i));
        }
        return builder.toString();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private LinearLayout page() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(18));
        root.setBackgroundColor(COLOR_BG);
        return root;
    }

    private ScrollView scroll(View child) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(child);
        return scroll;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(round(COLOR_SURFACE, dp(8), Color.rgb(224, 228, 222)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, dp(10), 0, dp(10));
        card.setLayoutParams(params);
        return card;
    }

    private LinearLayout horizontal() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));
        return row;
    }

    private TextView title(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(COLOR_TEXT);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setTextSize(26);
        view.setGravity(Gravity.START);
        view.setPadding(0, dp(8), 0, dp(6));
        return view;
    }

    private TextView heading(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(COLOR_TEXT);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setTextSize(18);
        view.setPadding(0, dp(3), 0, dp(4));
        return view;
    }

    private TextView subtitle(String text) {
        TextView view = paragraph(text);
        view.setTextColor(COLOR_MUTED);
        return view;
    }

    private TextView paragraph(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(COLOR_TEXT);
        view.setTextSize(15);
        view.setLineSpacing(dp(2), 1.0f);
        view.setPadding(0, dp(2), 0, dp(10));
        return view;
    }

    private TextView centerText(String text) {
        TextView view = paragraph(text);
        view.setGravity(Gravity.CENTER_HORIZONTAL);
        view.setTextSize(16);
        return view;
    }

    private TextView smallText(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(COLOR_MUTED);
        view.setTextSize(13);
        view.setPadding(0, dp(2), 0, dp(2));
        return view;
    }

    private TextView label(String text) {
        TextView view = smallText(text);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setTextColor(COLOR_TEXT);
        return view;
    }

    private EditText input(String label, String hint) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setSingleLine(true);
        editText.setTextColor(COLOR_TEXT);
        editText.setHintTextColor(COLOR_MUTED);
        editText.setTextSize(16);
        editText.setInputType(InputType.TYPE_CLASS_TEXT);
        editText.setBackground(round(COLOR_SURFACE, dp(8), Color.rgb(216, 222, 216)));
        editText.setPadding(dp(12), 0, dp(12), 0);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        params.setMargins(0, dp(8), 0, dp(8));
        editText.setLayoutParams(params);
        editText.setContentDescription(label);
        return editText;
    }

    private Switch switchView(String text, boolean checked) {
        Switch view = new Switch(this);
        view.setText(text);
        view.setTextColor(COLOR_TEXT);
        view.setTextSize(15);
        view.setChecked(checked);
        view.setPadding(0, dp(8), 0, dp(8));
        return view;
    }

    private Button primaryButton(String text, View.OnClickListener listener) {
        Button button = baseButton(text, listener);
        button.setTextColor(Color.WHITE);
        button.setBackground(round(COLOR_GREEN, dp(8), Color.TRANSPARENT));
        return button;
    }

    private Button secondaryButton(String text, View.OnClickListener listener) {
        Button button = baseButton(text, listener);
        button.setTextColor(COLOR_GREEN);
        button.setBackground(round(Color.WHITE, dp(8), Color.rgb(198, 213, 201)));
        return button;
    }

    private Button baseButton(String text, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        button.setMinWidth(dp(96));
        button.setPadding(dp(10), 0, dp(10), 0);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(50));
        params.setMargins(dp(4), dp(6), dp(4), dp(6));
        button.setLayoutParams(params);
        return button;
    }

    private GradientDrawable round(int color, int radius, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        if (strokeColor != Color.TRANSPARENT) {
            drawable.setStroke(dp(1), strokeColor);
        }
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
