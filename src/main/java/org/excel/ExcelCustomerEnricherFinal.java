package org.excel;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

public class ExcelCustomerEnricherFinal {

    /* ================= CONFIG ================= */

    static class ColumnMapping {
        String columnName;
        String insertAfter;
        String dbField;

        ColumnMapping(String columnName, String insertAfter, String dbField) {
            this.columnName = columnName;
            this.insertAfter = insertAfter;
            this.dbField = dbField;
        }
    }

    static final String ORDER_COLUMN = "Customer Order No";

    static final List<String> HEADER_KEYS = List.of(
            "Merchant", "Customer Order No"
    );

    static final List<ColumnMapping> MAPPINGS = List.of(
            new ColumnMapping("Customer Name", "Customer Order No", "customerName"),
            new ColumnMapping("Customer Email", "Customer Name", "uid")
    );

    /* ================= MAIN ================= */

    public static void main(String[] args) throws Exception {

        List<String> files = List.of(
                "/Users/vinaythallapelly/Downloads/CC Orders Report_LOCAL.xlsx",
                "/Users/vinaythallapelly/Downloads/SLC_Customer Late Order Report20260215201500_LOCAL.xlsx",
                "/Users/vinaythallapelly/Downloads/SLC Orders Report_LOCAL.xlsx"
        );

        Files.createDirectories(Paths.get("/Users/vinaythallapelly/Downloads/output/"));
        for (String file : files) {
            try (Workbook wb = new XSSFWorkbook(new FileInputStream(file))) {

                for (int s = 0; s < wb.getNumberOfSheets(); s++) {
                    processSheet(wb.getSheetAt(s));
                }

                String outputName = Paths.get(file).getFileName()
                        .toString().replace(".xlsx", "_ENRICHED.xlsx");
                try (FileOutputStream fos =
                             new FileOutputStream("/Users/vinaythallapelly/Downloads/output/" + outputName)) {
                    wb.write(fos);
                }
            }
        }
    }

    /* ================= PROCESS SHEET ================= */

    private static void processSheet(Sheet sheet) {

        for (int r = 0; r <= sheet.getLastRowNum(); r++) {

            Row row = sheet.getRow(r);
            if (row == null) continue;

            if (!isHeaderRow(row)) continue;

            Map<String,Integer> indexMap = buildIndexMap(row);

            int blockEnd = findBlockEnd(sheet, r + 1);

            insertColumns(sheet, r, blockEnd, row, indexMap);

            indexMap = buildIndexMap(row);

            Set<String> codes = collectCodes(sheet, r + 1, blockEnd, indexMap);
            Map<String, OrderCustomerData> db = dummyFetch(codes);

            populate(sheet, r + 1, blockEnd, indexMap, db);

            r = blockEnd;
        }
    }

    /* ================= HEADER ================= */

    private static boolean isHeaderRow(Row row) {

        Set<String> values = new HashSet<>();
        for (Cell c : row) values.add(c.toString().trim());

        return values.containsAll(HEADER_KEYS);
    }

    private static Map<String,Integer> buildIndexMap(Row row) {

        Map<String,Integer> map = new HashMap<>();
        for (Cell c : row) map.put(c.toString().trim(), c.getColumnIndex());
        return map;
    }

    /* ================= BLOCK END ================= */

    private static int findBlockEnd(Sheet sheet, int start) {

        for (int i = start; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null || isHeaderRow(row)) return i - 1;
        }
        return sheet.getLastRowNum();
    }

    /* ================= INSERT COLUMNS ================= */

    private static void insertColumns(Sheet sheet,
                                      int headerRowIndex,
                                      int blockEnd,
                                      Row headerRow,
                                      Map<String,Integer> indexMap) {

        for (ColumnMapping m : MAPPINGS) {

            if (indexMap.containsKey(m.columnName)) continue;

            int pos = indexMap.get(m.insertAfter) + 1;

            // 🔹 shift cells safely row by row
            for (int r = headerRowIndex; r <= blockEnd; r++) {

                Row row = sheet.getRow(r);
                if (row == null) continue;

                int last = row.getLastCellNum();

                for (int c = last; c >= pos; c--) {

                    Cell oldCell = row.getCell(c);
                    if (oldCell == null) continue;

                    Cell newCell = row.createCell(c + 1);
                    copyCell(oldCell, newCell);
                    row.removeCell(oldCell);
                }
            }

            // 🔹 update merged regions
            int blockStart = findBlockStart(sheet, headerRowIndex);
            shiftMergedRegions(sheet, blockStart, blockEnd, pos);

            // 🔹 create header
            Cell ref = headerRow.getCell(indexMap.get(m.insertAfter));
            Cell newHeader = headerRow.createCell(pos);
            newHeader.setCellValue(m.columnName);
            if (ref != null) newHeader.setCellStyle(ref.getCellStyle());

            indexMap.clear();
            indexMap.putAll(buildIndexMap(headerRow));
        }
    }

    private static int findBlockStart(Sheet sheet, int headerRowIndex) {

        for (int i = headerRowIndex - 1; i >= 0; i--) {

            Row row = sheet.getRow(i);
            if (row == null) continue;

            String first = row.getCell(0) == null ? "" :
                    row.getCell(0).toString().trim();

            // stop when previous section ends
            if (first.startsWith("Page") || first.startsWith("Orders Report"))
                return i + 1;
        }

        return 0;
    }

    /* ================= MERGED REGION SHIFT ================= */

    private static void shiftMergedRegions(Sheet sheet,
                                           int startRow,
                                           int endRow,
                                           int col) {

        List<CellRangeAddress> regions = new ArrayList<>();

        // 🔹 collect regions first
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            regions.add(sheet.getMergedRegion(i));
        }

        // 🔹 remove all merged regions from sheet
        for (int i = sheet.getNumMergedRegions() - 1; i >= 0; i--) {
            sheet.removeMergedRegion(i);
        }

        // 🔹 shift only those inside block
        for (CellRangeAddress region : regions) {

            if (region.getFirstRow() >= startRow &&
                    region.getLastRow() <= endRow &&
                    region.getFirstColumn() >= col) {

                region.setFirstColumn(region.getFirstColumn() + 1);
                region.setLastColumn(region.getLastColumn() + 1);
            }

            sheet.addMergedRegion(region);
        }
    }

    /* ================= POPULATE ================= */

    private static void populate(Sheet sheet,
                                 int start,
                                 int end,
                                 Map<String,Integer> indexMap,
                                 Map<String,OrderCustomerData> db) {

        int orderIdx = indexMap.get(ORDER_COLUMN);

        for (int r = start; r <= end; r++) {

            Row row = sheet.getRow(r);
            if (!isRealDataRow(row)) continue;

            Cell c = row.getCell(orderIdx, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            if (c == null) continue;

            String code = c.toString().trim();
            if (code.isEmpty()) continue;

            OrderCustomerData data = db.get(code);
            if (data == null) continue;

            for (ColumnMapping m : MAPPINGS) {

                int col = indexMap.get(m.columnName);

                Cell target = row.getCell(col);
                if (target == null) {
                    target = row.createCell(col);
                    Cell left = row.getCell(col - 1);
                    if (left != null) target.setCellStyle(left.getCellStyle());
                }

                target.setCellValue(getValue(m.dbField, data));
            }
        }
    }

    /* ================= VALID DATA ROW ================= */

    private static boolean isRealDataRow(Row row) {

        if (row == null) return false;

        Cell first = row.getCell(0, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (first == null) return false;

        String v = first.toString().trim();

        if (v.isEmpty()) return false;
        if (v.equalsIgnoreCase("Merchant")) return false;
        if (v.startsWith("Order Type")) return false;
        if (v.startsWith("Orders Report")) return false;
        if (v.startsWith("Page")) return false;
        if (v.startsWith("Storer")) return false;

        return true;
    }

    /* ================= CELL COPY ================= */

    private static void copyCell(Cell src, Cell tgt) {

        tgt.setCellStyle(src.getCellStyle());

        switch (src.getCellType()) {
            case STRING -> tgt.setCellValue(src.getStringCellValue());
            case NUMERIC -> tgt.setCellValue(src.getNumericCellValue());
            case BOOLEAN -> tgt.setCellValue(src.getBooleanCellValue());
            default -> tgt.setCellValue(src.toString());
        }
    }

    /* ================= DUMMY DB ================= */

    static class OrderCustomerData {
        String firstName;
        String lastName;
        String uid;
    }

    private static Map<String,OrderCustomerData> dummyFetch(Set<String> codes) {

        Map<String,OrderCustomerData> map = new HashMap<>();

        for (String c : codes) {
            OrderCustomerData d = new OrderCustomerData();
            d.firstName = "John";
            d.lastName = "Doe";
            d.uid = c.toLowerCase() + "@mail.com";
            map.put(c, d);
        }
        return map;
    }

    private static Set<String> collectCodes(Sheet sheet,
                                            int start,
                                            int end,
                                            Map<String,Integer> indexMap) {

        Set<String> set = new HashSet<>();
        int idx = indexMap.get(ORDER_COLUMN);

        for (int r = start; r <= end; r++) {
            Row row = sheet.getRow(r);
            if (!isRealDataRow(row)) continue;

            Cell c = row.getCell(idx, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
            if (c != null) {
                String v = c.toString().trim();
                if (!v.isEmpty()) set.add(v);
            }
        }
        return set;
    }

    private static String getValue(String field, OrderCustomerData d) {
        return switch (field) {
            case "customerName" -> d.firstName + " " + d.lastName;
            case "uid" -> d.uid;
            default -> "";
        };
    }
}