package org.example;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * CSV -> IMPEX generator.
 * Produces output like:
 * UPDATE Offer;id[unique=true];minQuantityAlert
 * ;4422;5
 * ;3344;6
 */
public class CsvImpexGenerator {

    private static final String CSV_PATH = "/Users/vinaythallapelly/Downloads/Offer_PROD.csv";
    private static final String OUTPUT_DIR = "/Users/vinaythallapelly/Downloads/impex_output";
    private static final int BATCH_SIZE = 10000;

    // IMPEX header (exact single header line you requested)
    private static final String IMPEX_HEADER = "UPDATE Offer;id[unique=true];lowQuantityAlert";
    // Each data line should start with a semicolon
    private static final String IMPEX_DATA_TEMPLATE = ";%s;%s";

    public static void main(String[] args) {
        try {
            generateImpexFromCsv(Paths.get(CSV_PATH), Paths.get(OUTPUT_DIR), BATCH_SIZE);
            System.out.println("✅ IMPEX generation completed.");
        } catch (Exception e) {
            System.err.println("❌ Failed: " + e.getMessage());
        }
    }

    public static void generateImpexFromCsv(Path csvPath, Path outputDir, int batchSize) throws IOException {
        if (!Files.exists(csvPath)) throw new FileNotFoundException("CSV file not found: " + csvPath);
        if (!Files.exists(outputDir)) Files.createDirectories(outputDir);

        try (BufferedReader reader = Files.newBufferedReader(csvPath, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine == null) throw new IllegalStateException("Empty CSV file");

            List<String> headers = parseCsvLine(headerLine);
            Map<String, Integer> headerIndex = buildHeaderIndex(headers);

            Integer offerIdIdx = findColumn(headerIndex, "offer", "offerId", "offer_id", "id");
            Integer lowstockIdx = findColumn(headerIndex, "lowstock", "low_stock", "minQuantityAlert");

            if (offerIdIdx == null || lowstockIdx == null) {
                throw new IllegalStateException("CSV must contain columns for offerId and lowstock. Found headers: " + headers);
            }

            List<String> batch = new ArrayList<>(batchSize);
            String line;
            int total = 0;
            int fileCounter = 1;

            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                List<String> cols = parseCsvLine(line);
                String offerId = safeGet(cols, offerIdIdx);
                String lowStock = safeGet(cols, lowstockIdx);

                if (offerId.isEmpty() || lowStock.isBlank()) continue;

                String dataLine = String.format(IMPEX_DATA_TEMPLATE, escapeImpex(offerId), escapeImpex(lowStock));
                batch.add(dataLine);
                total++;

                if (batch.size() >= batchSize) {
                    writeBatch(outputDir, batch, fileCounter++);
                    batch.clear();
                }
            }

            if (!batch.isEmpty()) writeBatch(outputDir, batch, fileCounter++);

            System.out.printf("Total records processed: %d. Files created: %d%n", total, fileCounter - 1);
        }
    }

    private static void writeBatch(Path outputDir, List<String> batchLines, int fileNumber) throws IOException {
        String fileName = String.format("offers_part_%03d.impex", fileNumber);
        Path outFile = outputDir.resolve(fileName);

        try (BufferedWriter writer = Files.newBufferedWriter(outFile, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            // write header once
            writer.write(IMPEX_HEADER);
            writer.newLine();
            // write data rows (each already starts with a semicolon)
            for (String l : batchLines) {
                writer.write(l);
                writer.newLine();
            }
        }
        System.out.println("Written " + batchLines.size() + " records to " + outFile);
    }

    private static Map<String, Integer> buildHeaderIndex(List<String> headers) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String h = headers.get(i);
            if (h != null) map.put(h.trim().toLowerCase(), i);
        }
        return map;
    }

    private static Integer findColumn(Map<String, Integer> headerIndex, String... candidates) {
        for (String c : candidates) {
            Integer idx = headerIndex.get(c.toLowerCase());
            if (idx != null) return idx;
        }
        return null;
    }

    private static String safeGet(List<String> cols, int idx) {
        if (idx < 0 || idx >= cols.size()) return "";
        return cols.get(idx).trim();
    }

    // Basic CSV parser (handles quoted fields and double-quote escaping)
    private static List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        if (line == null) return result;

        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        int len = line.length();
        for (int i = 0; i < len; i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < len && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++; // skip next quote
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                result.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        result.add(cur.toString());
        return result;
    }

    private static String escapeImpex(String val) {
        if (val == null) return "";
        return val.replace("\\", "\\\\").replace(";", "\\;").trim();
    }
}