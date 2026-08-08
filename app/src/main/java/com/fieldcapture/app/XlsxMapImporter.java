package com.fieldcapture.app;

import android.content.Context;
import android.net.Uri;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class XlsxMapImporter {
    private XlsxMapImporter() {
    }

    static final class ImportResult {
        final List<Models.Plot> plots = new ArrayList<>();
        int rows;
        int columns;
        int unavailableCount;
        int duplicateNameCount;
        final List<String> duplicateNames = new ArrayList<>();
    }

    private static final class RawCell {
        int excelRow;
        int excelColumn;
        String text;
    }

    static ImportResult importMap(Context context, Uri uri, String taskId, String routeMode) throws Exception {
        List<String> sharedStrings = readSharedStrings(context, uri);
        String sheetPath = findFirstSheetPath(context, uri);
        if (sheetPath == null) {
            throw new IllegalArgumentException("没有在 Excel 中找到工作表");
        }
        List<RawCell> cells = readSheetCells(context, uri, sheetPath, sharedStrings);
        if (cells.isEmpty()) {
            throw new IllegalArgumentException("Excel 地图中没有可识别的小区");
        }

        int minRow = Integer.MAX_VALUE;
        int minColumn = Integer.MAX_VALUE;
        int maxRow = 0;
        int maxColumn = 0;
        for (RawCell cell : cells) {
            minRow = Math.min(minRow, cell.excelRow);
            minColumn = Math.min(minColumn, cell.excelColumn);
            maxRow = Math.max(maxRow, cell.excelRow);
            maxColumn = Math.max(maxColumn, cell.excelColumn);
        }

        ImportResult result = new ImportResult();
        result.rows = maxRow - minRow + 1;
        result.columns = maxColumn - minColumn + 1;

        HashMap<String, Integer> nameCounts = new HashMap<>();
        for (RawCell cell : cells) {
            String normalizedName = cell.text.trim();
            if (normalizedName.isEmpty()) {
                continue;
            }
            Integer count = nameCounts.get(normalizedName);
            nameCounts.put(normalizedName, count == null ? 1 : count + 1);
        }
        for (Map.Entry<String, Integer> entry : nameCounts.entrySet()) {
            if (entry.getValue() > 1 && !isUnavailableText(entry.getKey())) {
                result.duplicateNameCount += entry.getValue();
                result.duplicateNames.add(entry.getKey() + " x" + entry.getValue());
            }
        }
        Collections.sort(result.duplicateNames);

        for (RawCell cell : cells) {
            String name = cell.text.trim();
            if (name.isEmpty()) {
                continue;
            }
            Models.Plot plot = new Models.Plot();
            plot.id = UUID.randomUUID().toString();
            plot.taskId = taskId;
            plot.plotName = name;
            plot.rowIndex = cell.excelRow - minRow + 1;
            plot.columnIndex = cell.excelColumn - minColumn + 1;
            plot.excelRow = cell.excelRow;
            plot.excelColumn = cell.excelColumn;
            plot.sortOrder = -1;
            plot.rating = null;
            plot.note = null;

            String[] nameParts = splitPlotName(name);
            plot.plotId = nameParts[0];
            plot.plotAlias = nameParts[1];

            if (isUnavailableText(name)) {
                plot.status = Models.STATUS_UNAVAILABLE;
                result.unavailableCount++;
            } else {
                plot.status = Models.STATUS_PENDING;
            }
            result.plots.add(plot);
        }

        assignSortOrder(result.plots, routeMode);
        return result;
    }

    private static void assignSortOrder(List<Models.Plot> plots, String routeMode) {
        HashMap<Integer, List<Models.Plot>> byColumn = new HashMap<>();
        HashSet<Integer> columns = new HashSet<>();
        for (Models.Plot plot : plots) {
            if (Models.STATUS_UNAVAILABLE.equals(plot.status)) {
                continue;
            }
            List<Models.Plot> columnPlots = byColumn.get(plot.columnIndex);
            if (columnPlots == null) {
                columnPlots = new ArrayList<>();
                byColumn.put(plot.columnIndex, columnPlots);
            }
            columnPlots.add(plot);
            columns.add(plot.columnIndex);
        }

        ArrayList<Integer> sortedColumns = new ArrayList<>(columns);
        Collections.sort(sortedColumns);
        int order = 0;
        int visitIndex = 0;
        for (Integer column : sortedColumns) {
            List<Models.Plot> columnPlots = byColumn.get(column);
            if (columnPlots == null) {
                continue;
            }
            Collections.sort(columnPlots, new Comparator<Models.Plot>() {
                @Override
                public int compare(Models.Plot left, Models.Plot right) {
                    return Integer.compare(left.rowIndex, right.rowIndex);
                }
            });
            boolean reverse = Models.ROUTE_SNAKE.equals(routeMode) && visitIndex % 2 == 1;
            if (reverse) {
                Collections.reverse(columnPlots);
            }
            for (Models.Plot plot : columnPlots) {
                plot.sortOrder = order++;
            }
            visitIndex++;
        }
    }

    private static List<String> readSharedStrings(Context context, Uri uri) throws Exception {
        List<String> strings = new ArrayList<>();
        try (ZipInputStream zip = openZip(context, uri)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!"xl/sharedStrings.xml".equals(entry.getName())) {
                    continue;
                }
                XmlPullParser parser = XmlPullParserFactory.newInstance().newPullParser();
                parser.setInput(zip, "UTF-8");
                StringBuilder current = null;
                boolean inText = false;
                int event = parser.getEventType();
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG) {
                        String name = parser.getName();
                        if ("si".equals(name)) {
                            current = new StringBuilder();
                        } else if ("t".equals(name) && current != null) {
                            inText = true;
                        }
                    } else if (event == XmlPullParser.TEXT && inText && current != null) {
                        current.append(parser.getText());
                    } else if (event == XmlPullParser.END_TAG) {
                        String name = parser.getName();
                        if ("t".equals(name)) {
                            inText = false;
                        } else if ("si".equals(name) && current != null) {
                            strings.add(current.toString());
                            current = null;
                        }
                    }
                    event = parser.next();
                }
                return strings;
            }
        }
        return strings;
    }

    private static String findFirstSheetPath(Context context, Uri uri) throws Exception {
        String fallback = null;
        try (ZipInputStream zip = openZip(context, uri)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (name.startsWith("xl/worksheets/") && name.endsWith(".xml")) {
                    if ("xl/worksheets/sheet1.xml".equals(name)) {
                        return name;
                    }
                    if (fallback == null) {
                        fallback = name;
                    }
                }
            }
        }
        return fallback;
    }

    private static List<RawCell> readSheetCells(Context context, Uri uri, String sheetPath, List<String> sharedStrings) throws Exception {
        ArrayList<RawCell> cells = new ArrayList<>();
        try (ZipInputStream zip = openZip(context, uri)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!sheetPath.equals(entry.getName())) {
                    continue;
                }
                XmlPullParser parser = XmlPullParserFactory.newInstance().newPullParser();
                parser.setInput(zip, "UTF-8");
                int currentRow = 0;
                int inferredColumn = 0;
                String cellRef = null;
                String cellType = null;
                StringBuilder value = null;
                boolean inCellValue = false;

                int event = parser.getEventType();
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG) {
                        String name = parser.getName();
                        if ("row".equals(name)) {
                            currentRow = parseInt(parser.getAttributeValue(null, "r"), currentRow + 1);
                            inferredColumn = 0;
                        } else if ("c".equals(name)) {
                            cellRef = parser.getAttributeValue(null, "r");
                            cellType = parser.getAttributeValue(null, "t");
                            value = new StringBuilder();
                            if (cellRef == null || cellRef.isEmpty()) {
                                inferredColumn++;
                            }
                        } else if (("v".equals(name) || "t".equals(name)) && value != null) {
                            inCellValue = true;
                        }
                    } else if (event == XmlPullParser.TEXT && inCellValue && value != null) {
                        value.append(parser.getText());
                    } else if (event == XmlPullParser.END_TAG) {
                        String name = parser.getName();
                        if ("v".equals(name) || "t".equals(name)) {
                            inCellValue = false;
                        } else if ("c".equals(name) && value != null) {
                            int row = cellRef == null ? currentRow : rowFromRef(cellRef, currentRow);
                            int column = cellRef == null ? inferredColumn : columnFromRef(cellRef);
                            if (cellRef != null) {
                                inferredColumn = column;
                            }
                            String text = cellText(value.toString(), cellType, sharedStrings);
                            if (text != null && !text.trim().isEmpty()) {
                                RawCell cell = new RawCell();
                                cell.excelRow = row;
                                cell.excelColumn = column;
                                cell.text = text.trim();
                                cells.add(cell);
                            }
                            cellRef = null;
                            cellType = null;
                            value = null;
                            inCellValue = false;
                        }
                    }
                    event = parser.next();
                }
                return cells;
            }
        }
        return cells;
    }

    private static String cellText(String raw, String type, List<String> sharedStrings) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        if ("s".equals(type)) {
            int index = parseInt(value, -1);
            if (index >= 0 && index < sharedStrings.size()) {
                return sharedStrings.get(index);
            }
            return "";
        }
        return value;
    }

    private static String[] splitPlotName(String name) {
        String trimmed = name.trim();
        int open = trimmed.indexOf('(');
        int close = trimmed.lastIndexOf(')');
        if (open > 0 && close > open) {
            String main = trimmed.substring(0, open).trim();
            String alias = trimmed.substring(open + 1, close).trim();
            return new String[]{main.isEmpty() ? trimmed : main, alias.isEmpty() ? null : alias};
        }
        int cOpen = trimmed.indexOf('（');
        int cClose = trimmed.lastIndexOf('）');
        if (cOpen > 0 && cClose > cOpen) {
            String main = trimmed.substring(0, cOpen).trim();
            String alias = trimmed.substring(cOpen + 1, cClose).trim();
            return new String[]{main.isEmpty() ? trimmed : main, alias.isEmpty() ? null : alias};
        }
        return new String[]{trimmed, null};
    }

    private static boolean isUnavailableText(String text) {
        String normalized = text == null ? "" : text.trim().toUpperCase(Locale.ROOT);
        return "缺失".equals(normalized)
                || "缺".equals(normalized)
                || "无".equals(normalized)
                || "NA".equals(normalized)
                || "N/A".equals(normalized);
    }

    private static int columnFromRef(String ref) {
        int column = 0;
        for (int i = 0; i < ref.length(); i++) {
            char c = ref.charAt(i);
            if (c >= 'A' && c <= 'Z') {
                column = column * 26 + (c - 'A' + 1);
            } else if (c >= 'a' && c <= 'z') {
                column = column * 26 + (c - 'a' + 1);
            } else {
                break;
            }
        }
        return Math.max(column, 1);
    }

    private static int rowFromRef(String ref, int fallback) {
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < ref.length(); i++) {
            char c = ref.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            }
        }
        return parseInt(digits.toString(), fallback);
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static ZipInputStream openZip(Context context, Uri uri) throws Exception {
        InputStream input = context.getContentResolver().openInputStream(uri);
        if (input == null) {
            throw new IllegalArgumentException("无法打开 Excel 文件");
        }
        return new ZipInputStream(new BufferedInputStream(input));
    }
}
