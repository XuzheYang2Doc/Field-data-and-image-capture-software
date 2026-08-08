package com.fieldcapture.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

public final class ImageFileProvider extends ContentProvider {
    static final String AUTHORITY = "com.fieldcapture.app.files";

    static Uri uriForFile(File file) {
        return new Uri.Builder()
                .scheme("content")
                .authority(AUTHORITY)
                .appendPath("capture")
                .appendQueryParameter("path", file.getAbsolutePath())
                .build();
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        return "image/jpeg";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        File file;
        try {
            file = resolveFile(uri);
        } catch (FileNotFoundException e) {
            return null;
        }
        String[] columns = projection == null ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : projection;
        MatrixCursor cursor = new MatrixCursor(columns, 1);
        Object[] values = new Object[columns.length];
        for (int i = 0; i < columns.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(columns[i])) {
                values[i] = file.getName();
            } else if (OpenableColumns.SIZE.equals(columns[i])) {
                values[i] = file.length();
            } else {
                values[i] = null;
            }
        }
        cursor.addRow(values);
        return cursor;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = resolveFile(uri);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new FileNotFoundException("Cannot create image directory");
        }
        int flags = ParcelFileDescriptor.MODE_READ_ONLY;
        if (mode != null && mode.contains("w")) {
            flags = ParcelFileDescriptor.MODE_READ_WRITE
                    | ParcelFileDescriptor.MODE_CREATE
                    | ParcelFileDescriptor.MODE_TRUNCATE;
        }
        return ParcelFileDescriptor.open(file, flags);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Insert is not supported");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }

    private File resolveFile(Uri uri) throws FileNotFoundException {
        String path = uri.getQueryParameter("path");
        if (path == null || path.trim().isEmpty() || getContext() == null) {
            throw new FileNotFoundException("Missing image path");
        }
        try {
            File target = new File(path).getCanonicalFile();
            File filesDir = getContext().getFilesDir().getCanonicalFile();
            File externalDir = getContext().getExternalFilesDir(null);
            File externalCanonical = externalDir == null ? null : externalDir.getCanonicalFile();
            if (isInside(target, filesDir) || (externalCanonical != null && isInside(target, externalCanonical))) {
                return target;
            }
        } catch (IOException ignored) {
            throw new FileNotFoundException("Invalid image path");
        }
        throw new FileNotFoundException("Image path is outside app storage");
    }

    private boolean isInside(File target, File base) throws IOException {
        String targetPath = target.getCanonicalPath();
        String basePath = base.getCanonicalPath();
        return targetPath.equals(basePath) || targetPath.startsWith(basePath + File.separator);
    }
}
