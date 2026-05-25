package org.example;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class ExcelReaderExpanded {

    // ------- CONFIGURABLE PARAMETERS -------
    private static final String EXCEL_PATH = "/Users/vinaythallapelly/Downloads/download-job-file-20251111183826.xlsx";
    private static final int HEADER_ROW_INDEX = 2; // zero-based index for header row
    private static final int START_FILL_ROW = 3;   // first data row to start populating (inclusive)
    private static final int END_FILL_ROW = 100;    // exclusive — stop before this row
    private static final int SKU_MIN = 100_000;
    private static final int SKU_MAX = 999_999;
    private static final List<String> BRAND_ROTATION = List.of(
            "SK-II", "JO MALONE LONDON"
    );

    public static void main(String[] args) {
        // You can override via args or environment if you want — simple example:
        final String excelFile = (args != null && args.length > 0) ? args[0] : EXCEL_PATH;

        try {
            populateProducts(excelFile, HEADER_ROW_INDEX, START_FILL_ROW, END_FILL_ROW);
            System.out.println("Done.");
        } catch (Exception e) {
            System.err.println("Failed to update excel: " + e.getMessage());
        }
    }

    public static void populateProducts(String excelFilePath,
                                        int headerRowIndex,
                                        int startFillRow,
                                        int endFillRowExclusive) throws IOException {
        Path p = Path.of(excelFilePath);
        if (!Files.exists(p)) {
            throw new IllegalArgumentException("File not found: " + excelFilePath);
        }

        try (FileInputStream fis = new FileInputStream(excelFilePath);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                throw new IllegalStateException("No sheets found in workbook");
            }

            Row headerRow = sheet.getRow(headerRowIndex);
            if (headerRow == null) {
                throw new IllegalStateException("Header row is missing at index " + headerRowIndex);
            }

            // map header name -> column index
            Map<String, Integer> headerIndex = buildHeaderIndex(headerRow);
            System.out.println("Header map: " + headerIndex);

            int productCounter = 1;
            for (int rowIndex = startFillRow; rowIndex < endFillRowExclusive; rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    row = sheet.createRow(rowIndex);
                }

                // Example strategy: rotate brand based on row index
                String brandForRow = BRAND_ROTATION.get((rowIndex - startFillRow) % BRAND_ROTATION.size());
                int price = priceForRow(rowIndex - startFillRow);
                int orderLeadTime = leadTimeForRow(rowIndex - startFillRow);

                for (Map.Entry<String, Integer> headerEntry : headerIndex.entrySet()) {
                    String header = headerEntry.getKey();
                    int colIndex = headerEntry.getValue();

                    switch (header) {
                        case "category" -> setCellValue(row, colIndex, "Beauty/All Perfumes/All Her Perfumes");
                        case "brand" -> setCellValue(row, colIndex, brandForRow);
                        case "productGroupName [en]", "productGroupName [zh]" ->
                                setCellValue(row, colIndex, "Auto " + brandForRow + " product " + productCounter);
                        case "description [en]", "description [zh]" ->
                                setCellValue(row, colIndex, "This is an automation product");
                        case "name [en]", "name [zh]" ->
                                setCellValue(row, colIndex, "Auto " + brandForRow + " product " + productCounter);
                        case "shop_sku" -> setCellValue(row, colIndex, randomInt(SKU_MIN, SKU_MAX));
                        case "ean" -> setCellValue(row, colIndex, randomInt(SKU_MIN, SKU_MAX));
                        case "image1" ->
                                setCellValue(row, colIndex, "https://telugumaata.publit.io/file/OIG2.jpg");
                        case "price" -> setCellValue(row, colIndex, price);
                        case "stockQuantity" -> setCellValue(row, colIndex, 1000);
                        case "orderLeadTime" -> setCellValue(row, colIndex, orderLeadTime);
                        case "isLandsideCollection" -> setCellValue(row, colIndex, "TRUE");
                        case "collectionType" -> setCellValue(row, colIndex, "BOTH");
                        case "deliveryType" -> setCellValue(row, colIndex, "BOTH");
                        case "rentalDeptCode" -> setCellValue(row, colIndex, randomInt(SKU_MIN, SKU_MAX));
                        default -> {
                            // fallback: do nothing or log unknown header
                            // System.out.println("Unknown header: " + header);
                        }
                    }
                }

                productCounter++;
            }

            // write back
            try (FileOutputStream fos = new FileOutputStream(excelFilePath)) {
                workbook.write(fos);
            }
            System.out.println("Excel file updated successfully: " + excelFilePath);
        }
    }

    // Build header name -> index map (trimmed lower-case key version can also be used)
    private static Map<String, Integer> buildHeaderIndex(Row headerRow) {
        Map<String, Integer> map = new LinkedHashMap<>();
        short first = headerRow.getFirstCellNum();
        short last = headerRow.getLastCellNum();
        if (first < 0) first = 0;
        for (int c = first; c < last; c++) {
            Cell cell = headerRow.getCell(c);
            if (cell == null) continue;
            String header = cell.getCellType() == CellType.STRING ? cell.getStringCellValue().trim() : cell.toString().trim();
            if (!header.isEmpty()) {
                map.put(header, c);
            }
        }
        return map;
    }

    // Generic setter: decides whether to set numeric or string cell
    private static void setCellValue(Row row, int colIndex, Object value) {
        Cell cell = row.getCell(colIndex);
        if (cell == null) {
            cell = row.createCell(colIndex);
        }
        if (value == null) {
            cell.setBlank();
            return;
        }
        if (value instanceof Number number) {
            cell.setCellType(CellType.NUMERIC);
            cell.setCellValue(number.doubleValue());
        } else if (value instanceof Boolean bool) {
            cell.setCellType(CellType.BOOLEAN);
            cell.setCellValue(bool);
        } else {
            cell.setCellType(CellType.STRING);
            cell.setCellValue(value.toString());
        }
    }

    // price tier example
    private static int priceForRow(int offsetFromStart) {
        int group = offsetFromStart / 15;
        return switch (group) {
            case 0 -> 50;
            case 1 -> 100;
            case 2 -> 250;
            case 3 -> 500;
            case 4 -> 1000;
            case 5 -> 2000;
            default -> 5000;
        };
    }

    private static int leadTimeForRow(int offsetFromStart) {
        if (offsetFromStart < 15) return 72;
        if (offsetFromStart < 30) return 36;
        if (offsetFromStart < 45) return 24;
        return 12;
    }

    private static int randomInt(int minInclusive, int maxInclusive) {
        return ThreadLocalRandom.current().nextInt(minInclusive, maxInclusive + 1);
    }
}
