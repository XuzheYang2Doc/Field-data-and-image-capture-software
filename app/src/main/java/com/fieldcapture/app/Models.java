package com.fieldcapture.app;

final class Models {
    private Models() {
    }

    static final String STATUS_PENDING = "pending";
    static final String STATUS_PHOTOGRAPHED = "photographed";
    static final String STATUS_COMPLETED = "completed";
    static final String STATUS_SKIPPED = "skipped";
    static final String STATUS_UNAVAILABLE = "unavailable";

    static final String ROUTE_SNAKE = "snake";
    static final String ROUTE_COLUMN = "column";

    static final class Task {
        String id;
        String name;
        String createdAt;
        String updatedAt;
        String routeMode;
        boolean quickRatingEnabled;
        boolean continuousCaptureEnabled;
        boolean voiceAnnounceEnabled;
        String ratingFieldName;
        String ratingOptions;
        int mapRows;
        int mapColumns;
    }

    static final class Plot {
        String id;
        String taskId;
        String plotId;
        String plotName;
        String plotAlias;
        int columnIndex;
        int rowIndex;
        int excelRow;
        int excelColumn;
        int sortOrder;
        String status;
        String rating;
        String note;

        String displayName() {
            return plotName == null || plotName.trim().isEmpty() ? plotId : plotName;
        }
    }

    static final class Photo {
        String id;
        String taskId;
        String plotId;
        String originalPath;
        String filename;
        String capturedAt;
        long fileSize;
        String mimeType;
        boolean primary;
    }

    static final class Stats {
        int total;
        int completed;
        int photographed;
        int pending;
        int skipped;
        int unavailable;
    }
}
