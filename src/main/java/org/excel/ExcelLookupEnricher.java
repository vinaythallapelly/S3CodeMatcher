package org.excel;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class ExcelLookupEnricher {

    /* ================= CONFIG ================= */

    static final String ORDER_COLUMN = "Customer Order No";

    // Column to insert → insert after column → DB field name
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

    static final List<ColumnMapping> COLUMN_MAPPINGS = List.of(
            new ColumnMapping("Customer Name", "Customer Order No", "customerName"),
            new ColumnMapping("Customer Email", "Customer Name", "email")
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

            try (Workbook workbook = new XSSFWorkbook(new FileInputStream(file))) {

                for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                    enrichSheet(workbook.getSheetAt(i));
                }

                String outputName = Paths.get(file).getFileName()
                        .toString().replace(".xlsx", "_ENRICHED.xlsx");

                try (FileOutputStream fos =
                             new FileOutputStream("/Users/vinaythallapelly/Downloads/output/" + outputName)) {
                    workbook.write(fos);
                }
            }
        }
    }

    /* ================= SHEET ENRICHMENT ================= */

    private static void enrichSheet(Sheet sheet) {

        Row headerRow = findHeaderRow(sheet);
        if (headerRow == null) return;

        Map<String, Integer> indexMap = buildIndexMap(headerRow);

        insertColumnsOnce(sheet, headerRow, indexMap);

        // rebuild index map after insertion
        indexMap = buildIndexMap(headerRow);

        // collect order codes
        Set<String> orderCodes = collectOrderCodes(sheet, indexMap);

        // fetch DB data (replace with DAO later)
        Map<String, Map<String, String>> dbMap =
                dummyFetch(orderCodes);

        populateRows(sheet, indexMap, dbMap);
    }

    /* ================= HEADER DETECTION ================= */

    private static Row findHeaderRow(Sheet sheet) {

        for (Row row : sheet) {

            boolean hasOrderCol = false;
            boolean hasMerchant = false;

            for (Cell cell : row) {
                String value = cell.toString().trim();

                if ("Customer Order No".equalsIgnoreCase(value))
                    hasOrderCol = true;

                if ("Merchant".equalsIgnoreCase(value))
                    hasMerchant = true;
            }

            if (hasOrderCol && hasMerchant) {
                return row;
            }
        }
        return null;
    }

    private static Map<String, Integer> buildIndexMap(Row headerRow) {

        Map<String, Integer> map = new HashMap<>();
        for (Cell cell : headerRow) {
            map.put(cell.toString().trim(), cell.getColumnIndex());
        }
        return map;
    }

    /* ================= INSERT COLUMNS ================= */

    private static void insertColumnsOnce(Sheet sheet,
                                          Row headerRow,
                                          Map<String, Integer> indexMap) {

        Workbook wb = sheet.getWorkbook();

        for (ColumnMapping mapping : COLUMN_MAPPINGS) {

            if (indexMap.containsKey(mapping.columnName)) continue;

            int insertPos = indexMap.get(mapping.insertAfter) + 1;

            for (Row row : sheet) {
                shiftRight(row, insertPos);
            }

            Cell refCell = headerRow.getCell(indexMap.get(mapping.insertAfter));
            Cell newHeader = headerRow.createCell(insertPos);
            newHeader.setCellValue(mapping.columnName);

            if (refCell != null)
                newHeader.setCellStyle(refCell.getCellStyle());

            sheet.autoSizeColumn(insertPos);

            indexMap.clear();
            indexMap.putAll(buildIndexMap(headerRow));
        }
    }

    private static void shiftRight(Row row, int startCol) {

        if (row == null) return;

        for (int c = row.getLastCellNum(); c >= startCol; c--) {
            Cell oldCell = row.getCell(c);
            if (oldCell == null) continue;

            Cell newCell = row.createCell(c + 1);
            copyCell(oldCell, newCell);
            row.removeCell(oldCell);
        }
    }

    /* ================= POPULATION ================= */

    private static Set<String> collectOrderCodes(Sheet sheet,
                                                 Map<String, Integer> indexMap) {

        Set<String> codes = new HashSet<>();
        Integer orderIdx = indexMap.get(ORDER_COLUMN);
        if (orderIdx == null) return codes;

        for (Row row : sheet) {
            if (row.getRowNum() == 0) continue;

            Cell cell = row.getCell(orderIdx);
            if (cell == null) continue;

            String code = cell.toString().trim();
            if (!code.isEmpty()) codes.add(code);
        }
        return codes;
    }

    private static void populateRows(Sheet sheet,
                                     Map<String, Integer> indexMap,
                                     Map<String, Map<String, String>> dbMap) {

        Integer orderIdx = indexMap.get(ORDER_COLUMN);
        if (orderIdx == null) return;

        for (Row row : sheet) {

            Cell orderCell = row.getCell(orderIdx);
            if (orderCell == null) continue;

            String orderCode = orderCell.toString().trim();
            if (orderCode.isEmpty()) continue;

            Map<String, String> data = dbMap.get(orderCode);
            if (data == null) continue;

            for (ColumnMapping mapping : COLUMN_MAPPINGS) {

                Integer colIdx = indexMap.get(mapping.columnName);
                if (colIdx == null) continue;

                Cell cell = row.getCell(colIdx);
                if (cell == null) cell = row.createCell(colIdx);

                String value = data.get(mapping.dbField);
                if (value != null) cell.setCellValue(value);
            }
        }
    }

    /* ================= HELPERS ================= */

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

    private static Map<String, Map<String, String>> dummyFetch(Set<String> codes) {

        Map<String, Map<String, String>> map = new HashMap<>();

        for (String code : codes) {
            Map<String, String> data = new HashMap<>();
            data.put("customerName", "John Doe");
            data.put("email", code.toLowerCase() + "@mail.com");
            map.put(code, data);
        }
        return map;
    }
}