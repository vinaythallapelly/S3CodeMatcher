package org.excel;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class ExcelCustomerEnricher {

    /* =========================
       CONFIGURATION (STATIC)
       ========================= */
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

    static class IntegrationConfig {
        String orderColumn;
        List<String> requestHeaders;
        List<String> dbFields;
        List<ColumnMapping> columnMappings;

        IntegrationConfig(String orderColumn,
                          List<String> requestHeaders,
                          List<String> dbFields,
                          List<ColumnMapping> columnMappings) {
            this.orderColumn = orderColumn;
            this.requestHeaders = requestHeaders;
            this.dbFields = dbFields;
            this.columnMappings = columnMappings;
        }
    }

    /* Example Config */
    static IntegrationConfig CONFIG = new IntegrationConfig(
            "Customer Order No",
            List.of("Merchant", "Customer Order No"),
            List.of("firstName", "lastName", "uid"),
            List.of(
                    new ColumnMapping("Customer Name", "Customer Order No", "customerName"),
                    new ColumnMapping("Customer Email", "Customer Name", "uid")
            )
    );

    /* =========================
       MAIN
       ========================= */
    public static void main(String[] args) throws Exception {

        List<String> files = List.of(
                "/mnt/data/SLC Orders Report_LOCAL.xlsx"
        );

        List<String> orderCodes = List.of(
                "S2512230003","S2512230002","S2512230001",
                "C2512110001","C2512030001"
        );

        prepareLocalTestData(files, orderCodes);
    }

    /* =========================
       PROCESSOR
       ========================= */
    public static void prepareLocalTestData(List<String> filePaths,
                                            List<String> localOrderCodes) throws Exception {

        Map<String, OrderCustomerData> dbData =
                dummyFetchCustomers(localOrderCodes);

        Files.createDirectories(Paths.get("output"));

        for (String path : filePaths) {

            try (Workbook workbook = new XSSFWorkbook(new FileInputStream(path))) {

                for (int s = 0; s < workbook.getNumberOfSheets(); s++) {
                    Sheet sheet = workbook.getSheetAt(s);
                    processSheet(sheet, dbData);
                }

                String fileName = Paths.get(path).getFileName().toString()
                        .replace(".xlsx", "_ENRICHED.xlsx");

                try (FileOutputStream fos =
                             new FileOutputStream("output/" + fileName)) {
                    workbook.write(fos);
                }
            }
        }
    }

    /* =========================
       SHEET PROCESSING
       ========================= */
    private static void processSheet(Sheet sheet,
                                     Map<String, OrderCustomerData> dbData) {

        Map<String, Integer> columnIndexMap = new HashMap<>();
        boolean headerDetected = false;

        for (int i = 0; i <= sheet.getLastRowNum(); i++) {

            Row row = sheet.getRow(i);
            if (row == null) continue;

            if (isHeaderRow(row)) {
                columnIndexMap = buildColumnIndexMap(row);
                insertConfiguredColumns(sheet, row, columnIndexMap);
                headerDetected = true;
                continue;
            }

            if (!headerDetected) continue;

            Cell orderCell = row.getCell(columnIndexMap.get(CONFIG.orderColumn));
            if (orderCell == null) continue;

            String orderCode = orderCell.toString().trim();
            if (orderCode.isEmpty()) continue;

            OrderCustomerData data = dbData.get(orderCode);
            if (data == null) continue;

            populateRow(row, columnIndexMap, data);
        }
    }

    /* =========================
       HEADER DETECTION
       ========================= */
    private static boolean isHeaderRow(Row row) {

        Set<String> rowValues = new HashSet<>();

        for (Cell cell : row) {
            rowValues.add(cell.toString().trim());
        }

        return rowValues.containsAll(CONFIG.requestHeaders);
    }

    private static Map<String, Integer> buildColumnIndexMap(Row headerRow) {

        Map<String, Integer> map = new HashMap<>();

        for (Cell cell : headerRow) {
            map.put(cell.toString().trim(), cell.getColumnIndex());
        }

        return map;
    }

    /* =========================
       COLUMN INSERTION
       ========================= */
    private static void insertConfiguredColumns(Sheet sheet,
                                                Row headerRow,
                                                Map<String, Integer> indexMap) {

        for (ColumnMapping mapping : CONFIG.columnMappings) {

            if (indexMap.containsKey(mapping.newColumn)) continue;

            int insertPos = indexMap.get(mapping.insertAfter) + 1;

            shiftColumnsRight(sheet, insertPos);

            Cell newHeaderCell = headerRow.createCell(insertPos);
            newHeaderCell.setCellValue(mapping.newColumn);

            rebuildIndexMap(headerRow, indexMap);
        }
    }

    private static void shiftColumnsRight(Sheet sheet, int startCol) {

        for (Row row : sheet) {
            for (int col = row.getLastCellNum(); col >= startCol; col--) {
                Cell oldCell = row.getCell(col);
                if (oldCell != null) {
                    Cell newCell = row.createCell(col + 1);
                    newCell.setCellValue(oldCell.toString());
                    row.removeCell(oldCell);
                }
            }
        }
    }

    private static void rebuildIndexMap(Row headerRow,
                                        Map<String, Integer> indexMap) {

        indexMap.clear();
        for (Cell cell : headerRow) {
            indexMap.put(cell.toString().trim(), cell.getColumnIndex());
        }
    }

    /* =========================
       ROW POPULATION
       ========================= */
    private static void populateRow(Row row,
                                    Map<String, Integer> indexMap,
                                    OrderCustomerData data) {

        for (ColumnMapping mapping : CONFIG.columnMappings) {

            Integer colIndex = indexMap.get(mapping.newColumn);
            if (colIndex == null) continue;

            Cell cell = row.getCell(colIndex);
            if (cell == null) cell = row.createCell(colIndex);

            String value = getValueByField(mapping.dbField, data);
            cell.setCellValue(value);
        }
    }

    private static String getValueByField(String field,
                                          OrderCustomerData data) {

        return switch (field) {
            case "customerName" -> data.getFirstName() + " " + data.getLastName();
            case "firstName" -> data.getFirstName();
            case "lastName" -> data.getLastName();
            case "uid" -> data.getUid();
            default -> "";
        };
    }

    /* =========================
       DUMMY DB
       ========================= */
    private static Map<String, OrderCustomerData> dummyFetchCustomers(List<String> codes) {

        Map<String, OrderCustomerData> map = new HashMap<>();

        for (String code : codes) {
            OrderCustomerData d = new OrderCustomerData();
            d.setOrderCode(code);
            d.setFirstName("John");
            d.setLastName("Doe");
            d.setUid(code.toLowerCase() + "@mail.com");
            map.put(code, d);
        }
        return map;
    }

    /* =========================
       MODEL
       ========================= */
    static class OrderCustomerData {

        private String orderCode;
        private String firstName;
        private String lastName;
        private String uid;

        public String getOrderCode() { return orderCode; }
        public void setOrderCode(String orderCode) { this.orderCode = orderCode; }

        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }

        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }

        public String getUid() { return uid; }
        public void setUid(String uid) { this.uid = uid; }
    }
}