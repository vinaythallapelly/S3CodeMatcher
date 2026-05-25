package org.example;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class ImpexFileGenerator {

    // ---------- CONFIGURABLE SETTINGS ----------
    private static final String EXCEL_PATH = "/Users/vinaythallapelly/Downloads/Product Additional Description.xlsx";
    private static final String OUTPUT_DIR = "/Users/vinaythallapelly/Downloads/impex_output";
    private static final int BATCH_SIZE = 3000; // Number of rows per IMPEX file

    // ---------- IMPEX HEADER TEMPLATE ----------
    private static final String IMPEX_HEADER = """
            $productCatalog=cagProductCatalog
            $productCatalogName=CAG Product Catalog
            $catalogVersion=catalogversion(catalog(id[default=$productCatalog]),version[default='Staged'])[unique=true,default=$productCatalog:Staged]

            $lang=en
            $lang_zh=zh

            # Update allProducts with localisations
            UPDATE Product;code[unique=true];$catalogVersion;additionalDescription[lang=$lang];additionalDescription[lang=$lang_zh]
            """;

    public static void main(String[] args) {
        try {
            generateImpexFiles();
            System.out.println("✅ Impex file generation completed successfully.");
        } catch (Exception e) {
            System.out.println("❌ Failed to generate impex files: " + e.getMessage());
        }
    }

    public static void generateImpexFiles() throws IOException {
        Path inputPath = Path.of(EXCEL_PATH);
        if (!Files.exists(inputPath)) {
            throw new FileNotFoundException("Excel file not found: " + EXCEL_PATH);
        }

        Path outputDir = Path.of(OUTPUT_DIR);
        if (!Files.exists(outputDir)) {
            Files.createDirectories(outputDir);
        }

        List<RowData> allRows = readExcelFile();
        System.out.println("Total records found: " + allRows.size());

        int total = allRows.size();
        int fileCount = (int) Math.ceil((double) total / BATCH_SIZE);

        for (int i = 0; i < total; i += BATCH_SIZE) {
            int end = Math.min(total, i + BATCH_SIZE);
            List<RowData> chunk = allRows.subList(i, end);
            String fileName = String.format("products_part_%03d.impex", (i / BATCH_SIZE) + 1);
            Path outFile = outputDir.resolve(fileName);
            writeImpexFile(outFile, chunk);
            System.out.println("📁 Written " + chunk.size() + " records to " + outFile);
        }

        System.out.println("✅ Total files created: " + fileCount);
    }

    private static void writeImpexFile(Path file, List<RowData> rows) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(IMPEX_HEADER);
            writer.newLine();

            for (RowData r : rows) {
                String line = String.format(";%s;;%s;%s",
                        escape(r.code),
                        quote(r.en),
                        quote(r.zh));
                writer.write(line);
                writer.newLine();
            }
        }
    }

    private static List<RowData> readExcelFile() throws IOException {
        List<RowData> rows = new ArrayList<>();

        try (FileInputStream fis = new FileInputStream(ImpexFileGenerator.EXCEL_PATH);
             Workbook workbook = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) throw new IllegalStateException("No sheet found in Excel file.");

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) throw new IllegalStateException("Missing header row in Excel.");

            Map<String, Integer> headerIndex = buildHeaderIndex(headerRow);

            Integer codeIdx = findColumn(headerIndex, "Code");
            Integer enIdx = findColumn(headerIndex, "additional description en");
            Integer zhIdx = findColumn(headerIndex, "additional description zh");

            if (codeIdx == null || enIdx == null || zhIdx == null) {
                throw new IllegalStateException("Required columns missing (Code, additional description en, additional description zh)");
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String code = getString(row.getCell(codeIdx));
                String en = getString(row.getCell(enIdx));
                String zh = getString(row.getCell(zhIdx));

                if (code.isEmpty()) continue;
                rows.add(new RowData(code, en, zh));
            }
        }

        return rows;
    }

    private static Map<String, Integer> buildHeaderIndex(Row headerRow) {
        Map<String, Integer> indexMap = new HashMap<>();
        for (Cell cell : headerRow) {
            String name = getString(cell);
            if (!name.isBlank()) {
                indexMap.put(name.trim().toLowerCase(), cell.getColumnIndex());
            }
        }
        return indexMap;
    }

    private static Integer findColumn(Map<String, Integer> map, String key) {
        return map.get(key.toLowerCase());
    }

    private static String getString(Cell cell) {
        if (cell == null) return "";
        cell.setCellType(CellType.STRING);
        return cell.getStringCellValue().trim();
    }

    // Escape semicolons, ampersands, and slashes safely (not wrapped)
    private static String escape(String val) {
        if (val == null) return "";
        return val.replace("\\", "\\\\")
                .replace(";", "\\;")
                .replace("&", "\\&")
                .replace("\n", " ")
                .replace("\r", " ")
                .trim();
    }

    // Wraps text in double quotes and escapes any embedded quotes
    private static String quote(String val) {
        if (val == null) return "\"\"";
        String safe = escape(val);
        safe = safe.replace("\"", "\\\"");
        return "\"" + safe + "\"";
    }

    private record RowData(String code, String en, String zh) {}
}
