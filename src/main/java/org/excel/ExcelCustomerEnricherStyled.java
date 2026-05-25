package org.excel;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class ExcelCustomerEnricherStyled {

    /* ================= CONFIG ================= */

    static class ColumnMapping {
        String newColumn;
        String insertAfter;
        String dbField;

        ColumnMapping(String newColumn, String insertAfter, String dbField) {
            this.newColumn = newColumn;
            this.insertAfter = insertAfter;
            this.dbField = dbField;
        }
    }

    static final String ORDER_COLUMN = "Customer Order No";

    static final List<String> REQUEST_HEADERS =
            List.of("Merchant", "Customer Order No");

    static final List<ColumnMapping> COLUMN_MAPPINGS = List.of(
            new ColumnMapping("Customer Name", "Customer Order No", "customerName"),
            new ColumnMapping("Customer Email", "Customer Name", "uid")
    );

    /* ================= MAIN ================= */

    public static void main(String[] args) throws Exception {

        List<String> files = List.of(
                "/Users/vinaythallapelly/Downloads/SLC Orders Report_LOCAL.xlsx"
        );

        Files.createDirectories(Paths.get("/Users/vinaythallapelly/Downloads/output/"));

        for (String path : files) {

            try (Workbook wb = new XSSFWorkbook(new FileInputStream(path))) {

                for (int s = 0; s < wb.getNumberOfSheets(); s++) {
                    processSheet(wb.getSheetAt(s));
                }

                String outName = Paths.get(path).getFileName()
                        .toString().replace(".xlsx", "_ENRICHED.xlsx");

                try (FileOutputStream fos = new FileOutputStream("/Users/vinaythallapelly/Downloads/output/" + outName)) {
                    wb.write(fos);
                }
            }
        }
    }

    /* ================= SHEET ================= */

    private static void processSheet(Sheet sheet) {

        for (int r = 0; r <= sheet.getLastRowNum(); r++) {

            Row row = sheet.getRow(r);
            if (row == null) continue;

            if (!isHeaderRow(row)) continue;

            Map<String, Integer> indexMap = buildIndexMap(row);

            int blockEnd = findBlockEnd(sheet, r + 1);

            insertColumnsInBlock(sheet, r, blockEnd, row, indexMap);

            Set<String> codes = collectCodes(sheet, r + 1, blockEnd, indexMap);

            Map<String, OrderCustomerData> db =
                    dummyFetchCustomers(codes);

            populateBlock(sheet, r + 1, blockEnd, indexMap, db);

            r = blockEnd;
        }
    }

    /* ================= BLOCK DETECTION ================= */

    private static int findBlockEnd(Sheet sheet, int startRow) {

        for (int i = startRow; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null || isHeaderRow(row)) return i - 1;
        }
        return sheet.getLastRowNum();
    }

    /* ================= HEADER ================= */

    private static boolean isHeaderRow(Row row) {

        Set<String> values = new HashSet<>();
        for (Cell c : row) values.add(c.toString().trim());

        return values.containsAll(REQUEST_HEADERS);
    }

    private static Map<String, Integer> buildIndexMap(Row row) {

        Map<String, Integer> map = new HashMap<>();
        for (Cell c : row) map.put(c.toString().trim(), c.getColumnIndex());
        return map;
    }

    /* ================= INSERT ================= */

    private static void insertColumnsInBlock(Sheet sheet,
                                             int headerRowIndex,
                                             int blockEnd,
                                             Row headerRow,
                                             Map<String, Integer> indexMap) {

        Workbook wb = sheet.getWorkbook();

        for (ColumnMapping mapping : COLUMN_MAPPINGS) {

            if (indexMap.containsKey(mapping.newColumn)) continue;

            int pos = indexMap.get(mapping.insertAfter) + 1;

            for (int r = headerRowIndex; r <= blockEnd; r++) {

                Row row = sheet.getRow(r);
                if (row == null) continue;

                for (int c = row.getLastCellNum(); c >= pos; c--) {
                    Cell oldCell = row.getCell(c);
                    if (oldCell == null) continue;

                    Cell newCell = row.createCell(c + 1);
                    copyCell(oldCell, newCell, sheet);
                }
            }

            Cell refCell = headerRow.getCell(indexMap.get(mapping.insertAfter));
            Cell newHeader = headerRow.createCell(pos);
            newHeader.setCellValue(mapping.newColumn);

            if (refCell != null)
                newHeader.setCellStyle(refCell.getCellStyle());

            sheet.autoSizeColumn(pos);

            indexMap.clear();
            indexMap.putAll(buildIndexMap(headerRow));
        }
    }

    /* ================= POPULATE ================= */

    private static void populateBlock(Sheet sheet,
                                      int start,
                                      int end,
                                      Map<String, Integer> indexMap,
                                      Map<String, OrderCustomerData> db) {

        for (int r = start; r <= end; r++) {

            Row row = sheet.getRow(r);
            if (row == null) continue;

            if (!isValidDataRow(row, indexMap)) continue;

            Cell orderCell = row.getCell(indexMap.get(ORDER_COLUMN));
            String code = orderCell.toString().trim();

            OrderCustomerData data = db.get(code);
            if (data == null) continue;

            for (ColumnMapping m : COLUMN_MAPPINGS) {

                Integer col = indexMap.get(m.newColumn);
                if (col == null) continue;

                Cell cell = row.getCell(col);
                if (cell == null) cell = row.createCell(col);

                cell.setCellValue(getValue(m.dbField, data));
            }
        }
    }

    /* ================= HELPERS ================= */

    private static void copyCell(Cell src, Cell tgt, Sheet sheet) {

        if (isMergedCell(src, sheet) && !isTopLeftCell(src, sheet)) {
            // 🔹 skip copying value for non top-left merged cells
            tgt.setBlank();
            return;
        }

        tgt.setCellStyle(src.getCellStyle());

        switch (src.getCellType()) {
            case STRING -> tgt.setCellValue(src.getStringCellValue());
            case NUMERIC -> tgt.setCellValue(src.getNumericCellValue());
            case BOOLEAN -> tgt.setCellValue(src.getBooleanCellValue());
            default -> tgt.setCellValue(src.toString());
        }
    }

    private static boolean isMergedCell(Cell cell, Sheet sheet) {
        for (CellRangeAddress region : sheet.getMergedRegions()) {
            if (region.isInRange(cell.getRowIndex(), cell.getColumnIndex())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTopLeftCell(Cell cell, Sheet sheet) {
        for (CellRangeAddress region : sheet.getMergedRegions()) {
            if (region.isInRange(cell.getRowIndex(), cell.getColumnIndex())) {
                return region.getFirstRow() == cell.getRowIndex()
                        && region.getFirstColumn() == cell.getColumnIndex();
            }
        }
        return true;
    }

    private static String getValue(String field, OrderCustomerData d) {

        return switch (field) {
            case "customerName" -> d.firstName + " " + d.lastName;
            case "uid" -> d.uid;
            default -> "";
        };
    }

    /* ================= DUMMY DB ================= */

    static class OrderCustomerData {
        String orderCode;
        String firstName;
        String lastName;
        String uid;
    }

    private static Map<String, OrderCustomerData> dummyFetchCustomers(Set<String> codes) {

        Map<String, OrderCustomerData> map = new HashMap<>();

        for (String c : codes) {
            OrderCustomerData d = new OrderCustomerData();
            d.orderCode = c;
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
                                            Map<String, Integer> indexMap) {

        Set<String> codes = new HashSet<>();

        for (int r = start; r <= end; r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;

            if (!isValidDataRow(row, indexMap)) continue;

            Cell c = row.getCell(indexMap.get(ORDER_COLUMN));
            codes.add(c.toString().trim());
        }
        return codes;
    }

    private static boolean isValidDataRow(Row row, Map<String,Integer> indexMap) {

        // 🔹 first column must be a real merchant value
        Cell firstCell = row.getCell(0, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (firstCell == null) return false;

        String firstVal = firstCell.toString().trim();

        if (firstVal.isEmpty()) return false;

        // Reject metadata rows
        if (firstVal.equalsIgnoreCase("Merchant")) return false;
        if (firstVal.startsWith("Order Type")) return false;
        if (firstVal.startsWith("Orders Report")) return false;
        if (firstVal.startsWith("Page")) return false;
        if (firstVal.startsWith("Storer")) return false;

        // 🔹 order column must exist
        Integer orderIdx = indexMap.get(ORDER_COLUMN);
        if (orderIdx == null) return false;

        Cell orderCell = row.getCell(orderIdx, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (orderCell == null) return false;

        String orderVal = orderCell.toString().trim();

        return !orderVal.isEmpty();
    }
}