package com.fieldcapture.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

final class AppDatabase extends SQLiteOpenHelper {
    private static final String DB_NAME = "field_capture.db";
    private static final int DB_VERSION = 1;

    AppDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tasks (" +
                "id TEXT PRIMARY KEY," +
                "name TEXT NOT NULL," +
                "created_at TEXT NOT NULL," +
                "updated_at TEXT NOT NULL," +
                "route_mode TEXT NOT NULL," +
                "quick_rating_enabled INTEGER NOT NULL," +
                "continuous_capture_enabled INTEGER NOT NULL," +
                "voice_announce_enabled INTEGER NOT NULL," +
                "rating_field_name TEXT NOT NULL," +
                "rating_options TEXT NOT NULL," +
                "map_rows INTEGER NOT NULL DEFAULT 0," +
                "map_columns INTEGER NOT NULL DEFAULT 0" +
                ")");
        db.execSQL("CREATE TABLE plots (" +
                "id TEXT PRIMARY KEY," +
                "task_id TEXT NOT NULL," +
                "plot_id TEXT," +
                "plot_name TEXT NOT NULL," +
                "plot_alias TEXT," +
                "column_index INTEGER NOT NULL," +
                "row_index INTEGER NOT NULL," +
                "excel_row INTEGER NOT NULL," +
                "excel_column INTEGER NOT NULL," +
                "sort_order INTEGER NOT NULL," +
                "status TEXT NOT NULL," +
                "rating TEXT," +
                "note TEXT," +
                "FOREIGN KEY(task_id) REFERENCES tasks(id) ON DELETE CASCADE" +
                ")");
        db.execSQL("CREATE INDEX idx_plots_task_route ON plots(task_id, sort_order)");
        db.execSQL("CREATE INDEX idx_plots_task_grid ON plots(task_id, row_index, column_index)");
        db.execSQL("CREATE INDEX idx_plots_task_name ON plots(task_id, plot_name)");
        db.execSQL("CREATE TABLE photos (" +
                "id TEXT PRIMARY KEY," +
                "task_id TEXT NOT NULL," +
                "plot_id TEXT NOT NULL," +
                "original_path TEXT NOT NULL," +
                "filename TEXT NOT NULL," +
                "captured_at TEXT NOT NULL," +
                "file_size INTEGER NOT NULL," +
                "mime_type TEXT NOT NULL," +
                "is_primary INTEGER NOT NULL," +
                "FOREIGN KEY(task_id) REFERENCES tasks(id) ON DELETE CASCADE," +
                "FOREIGN KEY(plot_id) REFERENCES plots(id) ON DELETE CASCADE" +
                ")");
        db.execSQL("CREATE INDEX idx_photos_plot ON photos(plot_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS photos");
        db.execSQL("DROP TABLE IF EXISTS plots");
        db.execSQL("DROP TABLE IF EXISTS tasks");
        onCreate(db);
    }

    void createTask(Models.Task task) {
        SQLiteDatabase db = getWritableDatabase();
        db.insertOrThrow("tasks", null, taskValues(task));
    }

    void updateTaskSettings(Models.Task task) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = taskValues(task);
        values.remove("id");
        values.remove("created_at");
        db.update("tasks", values, "id=?", new String[]{task.id});
    }

    void updateTaskMapSize(String taskId, int rows, int columns, String updatedAt) {
        ContentValues values = new ContentValues();
        values.put("map_rows", rows);
        values.put("map_columns", columns);
        values.put("updated_at", updatedAt);
        getWritableDatabase().update("tasks", values, "id=?", new String[]{taskId});
    }

    List<Models.Task> getTasks() {
        ArrayList<Models.Task> tasks = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("tasks", null, null, null, null, null, "updated_at DESC")) {
            while (cursor.moveToNext()) {
                tasks.add(readTask(cursor));
            }
        }
        return tasks;
    }

    Models.Task getTask(String id) {
        try (Cursor cursor = getReadableDatabase().query("tasks", null, "id=?", new String[]{id}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return readTask(cursor);
            }
        }
        return null;
    }

    void replacePlots(String taskId, List<Models.Plot> plots) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("photos", "task_id=?", new String[]{taskId});
            db.delete("plots", "task_id=?", new String[]{taskId});
            for (Models.Plot plot : plots) {
                db.insertOrThrow("plots", null, plotValues(plot));
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    List<Models.Plot> getPlotsForTask(String taskId) {
        return queryPlots("task_id=?", new String[]{taskId}, "row_index ASC, column_index ASC");
    }

    Models.Plot getPlot(String id) {
        List<Models.Plot> plots = queryPlots("id=?", new String[]{id}, null);
        return plots.isEmpty() ? null : plots.get(0);
    }

    Models.Plot getFirstTodoPlot(String taskId) {
        List<Models.Plot> plots = queryPlots(
                "task_id=? AND status IN (?, ?)",
                new String[]{taskId, Models.STATUS_PENDING, Models.STATUS_PHOTOGRAPHED},
                "sort_order ASC LIMIT 1");
        return plots.isEmpty() ? null : plots.get(0);
    }

    Models.Plot getNextTodoPlot(String taskId, int afterSortOrder) {
        List<Models.Plot> plots = queryPlots(
                "task_id=? AND sort_order>? AND status IN (?, ?)",
                new String[]{taskId, String.valueOf(afterSortOrder), Models.STATUS_PENDING, Models.STATUS_PHOTOGRAPHED},
                "sort_order ASC LIMIT 1");
        if (!plots.isEmpty()) {
            return plots.get(0);
        }
        return getFirstTodoPlot(taskId);
    }

    Models.Plot getNextRoutePlot(String taskId, int afterSortOrder) {
        List<Models.Plot> plots = queryPlots(
                "task_id=? AND sort_order>? AND sort_order>=0",
                new String[]{taskId, String.valueOf(afterSortOrder)},
                "sort_order ASC LIMIT 1");
        return plots.isEmpty() ? null : plots.get(0);
    }

    void updatePlotStatus(String plotId, String status) {
        ContentValues values = new ContentValues();
        values.put("status", status);
        getWritableDatabase().update("plots", values, "id=?", new String[]{plotId});
    }

    void updatePlotRating(String plotId, String rating, String status) {
        ContentValues values = new ContentValues();
        values.put("rating", rating);
        values.put("status", status);
        getWritableDatabase().update("plots", values, "id=?", new String[]{plotId});
    }

    void insertPhoto(Models.Photo photo) {
        getWritableDatabase().insertOrThrow("photos", null, photoValues(photo));
    }

    int getPhotoCount(String plotId) {
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM photos WHERE plot_id=?", new String[]{plotId})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    int getPlotNameCount(String taskId, String plotName) {
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM plots WHERE task_id=? AND plot_name=?",
                new String[]{taskId, plotName})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    List<Models.Photo> getPhotosForPlot(String plotId) {
        ArrayList<Models.Photo> photos = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("photos", null, "plot_id=?", new String[]{plotId}, null, null, "captured_at ASC")) {
            while (cursor.moveToNext()) {
                photos.add(readPhoto(cursor));
            }
        }
        return photos;
    }

    Models.Stats getStats(String taskId) {
        Models.Stats stats = new Models.Stats();
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT status, COUNT(*) FROM plots WHERE task_id=? GROUP BY status",
                new String[]{taskId})) {
            while (cursor.moveToNext()) {
                String status = cursor.getString(0);
                int count = cursor.getInt(1);
                if (Models.STATUS_COMPLETED.equals(status)) {
                    stats.completed = count;
                    stats.total += count;
                } else if (Models.STATUS_PHOTOGRAPHED.equals(status)) {
                    stats.photographed = count;
                    stats.total += count;
                } else if (Models.STATUS_PENDING.equals(status)) {
                    stats.pending = count;
                    stats.total += count;
                } else if (Models.STATUS_SKIPPED.equals(status)) {
                    stats.skipped = count;
                    stats.total += count;
                } else if (Models.STATUS_UNAVAILABLE.equals(status)) {
                    stats.unavailable = count;
                }
            }
        }
        return stats;
    }

    private List<Models.Plot> queryPlots(String selection, String[] args, String orderBy) {
        ArrayList<Models.Plot> plots = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("plots", null, selection, args, null, null, orderBy)) {
            while (cursor.moveToNext()) {
                plots.add(readPlot(cursor));
            }
        }
        return plots;
    }

    private ContentValues taskValues(Models.Task task) {
        ContentValues values = new ContentValues();
        values.put("id", task.id);
        values.put("name", task.name);
        values.put("created_at", task.createdAt);
        values.put("updated_at", task.updatedAt);
        values.put("route_mode", task.routeMode);
        values.put("quick_rating_enabled", task.quickRatingEnabled ? 1 : 0);
        values.put("continuous_capture_enabled", task.continuousCaptureEnabled ? 1 : 0);
        values.put("voice_announce_enabled", task.voiceAnnounceEnabled ? 1 : 0);
        values.put("rating_field_name", task.ratingFieldName);
        values.put("rating_options", task.ratingOptions);
        values.put("map_rows", task.mapRows);
        values.put("map_columns", task.mapColumns);
        return values;
    }

    private ContentValues plotValues(Models.Plot plot) {
        ContentValues values = new ContentValues();
        values.put("id", plot.id);
        values.put("task_id", plot.taskId);
        values.put("plot_id", plot.plotId);
        values.put("plot_name", plot.plotName);
        values.put("plot_alias", plot.plotAlias);
        values.put("column_index", plot.columnIndex);
        values.put("row_index", plot.rowIndex);
        values.put("excel_row", plot.excelRow);
        values.put("excel_column", plot.excelColumn);
        values.put("sort_order", plot.sortOrder);
        values.put("status", plot.status);
        values.put("rating", plot.rating);
        values.put("note", plot.note);
        return values;
    }

    private ContentValues photoValues(Models.Photo photo) {
        ContentValues values = new ContentValues();
        values.put("id", photo.id);
        values.put("task_id", photo.taskId);
        values.put("plot_id", photo.plotId);
        values.put("original_path", photo.originalPath);
        values.put("filename", photo.filename);
        values.put("captured_at", photo.capturedAt);
        values.put("file_size", photo.fileSize);
        values.put("mime_type", photo.mimeType);
        values.put("is_primary", photo.primary ? 1 : 0);
        return values;
    }

    private Models.Task readTask(Cursor cursor) {
        Models.Task task = new Models.Task();
        task.id = getString(cursor, "id");
        task.name = getString(cursor, "name");
        task.createdAt = getString(cursor, "created_at");
        task.updatedAt = getString(cursor, "updated_at");
        task.routeMode = getString(cursor, "route_mode");
        task.quickRatingEnabled = getInt(cursor, "quick_rating_enabled") == 1;
        task.continuousCaptureEnabled = getInt(cursor, "continuous_capture_enabled") == 1;
        task.voiceAnnounceEnabled = getInt(cursor, "voice_announce_enabled") == 1;
        task.ratingFieldName = getString(cursor, "rating_field_name");
        task.ratingOptions = getString(cursor, "rating_options");
        task.mapRows = getInt(cursor, "map_rows");
        task.mapColumns = getInt(cursor, "map_columns");
        return task;
    }

    private Models.Plot readPlot(Cursor cursor) {
        Models.Plot plot = new Models.Plot();
        plot.id = getString(cursor, "id");
        plot.taskId = getString(cursor, "task_id");
        plot.plotId = getString(cursor, "plot_id");
        plot.plotName = getString(cursor, "plot_name");
        plot.plotAlias = getString(cursor, "plot_alias");
        plot.columnIndex = getInt(cursor, "column_index");
        plot.rowIndex = getInt(cursor, "row_index");
        plot.excelRow = getInt(cursor, "excel_row");
        plot.excelColumn = getInt(cursor, "excel_column");
        plot.sortOrder = getInt(cursor, "sort_order");
        plot.status = getString(cursor, "status");
        plot.rating = getString(cursor, "rating");
        plot.note = getString(cursor, "note");
        return plot;
    }

    private Models.Photo readPhoto(Cursor cursor) {
        Models.Photo photo = new Models.Photo();
        photo.id = getString(cursor, "id");
        photo.taskId = getString(cursor, "task_id");
        photo.plotId = getString(cursor, "plot_id");
        photo.originalPath = getString(cursor, "original_path");
        photo.filename = getString(cursor, "filename");
        photo.capturedAt = getString(cursor, "captured_at");
        photo.fileSize = getLong(cursor, "file_size");
        photo.mimeType = getString(cursor, "mime_type");
        photo.primary = getInt(cursor, "is_primary") == 1;
        return photo;
    }

    private String getString(Cursor cursor, String column) {
        int index = cursor.getColumnIndexOrThrow(column);
        return cursor.isNull(index) ? null : cursor.getString(index);
    }

    private int getInt(Cursor cursor, String column) {
        return cursor.getInt(cursor.getColumnIndexOrThrow(column));
    }

    private long getLong(Cursor cursor, String column) {
        return cursor.getLong(cursor.getColumnIndexOrThrow(column));
    }
}
