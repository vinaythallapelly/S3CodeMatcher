package org.example;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.*;

/**
 * Utility to convert Offer CSV into Impex + FlexibleSearch queries.
 * - Supports flexible headers: offerId (mandatory), plus optional oosDeactivationDate & oosDeactivation.
 * - Batch size for both Impex and FlexibleSearch queries is configurable.
 */
public class CsvToImpexAndFlexibleSearch {

    // Configurable batch size
    private static final int FLEX_BATCH_SIZE = 100000;

    public static void main(String[] args) {
        // Change this to your CSV path
        String csvPath = "/Users/vinaythallapelly/Downloads/offers.csv";

        try {
            List<Map<String, String>> rows = readCsv(csvPath);
            System.out.println("Total offers from csv: " + rows.size());

            if (rows.isEmpty()) {
                System.out.println("No data found. Exiting.");
                return;
            }

            // 1) Prepare Impex in batches
            buildImpexBatches(rows);

            // 2) Prepare FlexibleSearch in batches
            buildFlexibleSearchBatches(rows);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Reads CSV dynamically: detects header columns and loads data accordingly.
     */
    private static List<Map<String, String>> readCsv(String filePath) throws IOException {
        List<Map<String, String>> data = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String headerLine = br.readLine();
            if (headerLine == null) return data;

            String[] headers = headerLine.split(";");
            Map<String, Integer> colIndex = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                colIndex.put(headers[i].trim(), i);
            }

            if (!colIndex.containsKey("offerId")) {
                throw new IllegalArgumentException("CSV must contain 'offerId' column as mandatory.");
            }

            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split(";");

                Map<String, String> row = new HashMap<>();
                row.put("offerId", parts[colIndex.get("offerId")].trim());

                if (colIndex.containsKey("oosDeactivationDate") && colIndex.get("oosDeactivationDate") < parts.length) {
                    row.put("oosDeactivationDate", parts[colIndex.get("oosDeactivationDate")].trim());
                }
                if (colIndex.containsKey("oosDeactivation") && colIndex.get("oosDeactivation") < parts.length) {
                    row.put("oosDeactivation", parts[colIndex.get("oosDeactivation")].trim());
                }
                data.add(row);
            }
        }
        return data;
    }

    /**
     * Builds Impex files in batches.
     */
    private static void buildImpexBatches(List<Map<String, String>> rows) throws IOException {
        int fileCounter = 1;
        int total = rows.size();

        boolean hasDate = rows.get(0).containsKey("oosDeactivationDate");
        boolean hasFlag = rows.get(0).containsKey("oosDeactivation");

        for (int start = 0; start < total; start += FLEX_BATCH_SIZE) {
            int end = Math.min(start + FLEX_BATCH_SIZE, total);
            List<Map<String, String>> batch = rows.subList(start, end);

            StringBuilder sb = new StringBuilder();
            sb.append("UPDATE Offer;id[unique=true]");
            if (hasDate) sb.append(";oosProductAutoDeactivationDate[dateformat=dd/MM/yyyy HH:mm:ss]");
            if (hasFlag) sb.append(";oosProductAutoDeactivation");
            sb.append("\n");

            for (Map<String, String> row : batch) {
                sb.append(";").append(row.get("offerId"));
                if (hasDate) sb.append(";").append(row.getOrDefault("oosDeactivationDate", ""));
                if (hasFlag) sb.append(";").append(row.getOrDefault("oosDeactivation", ""));
                sb.append("\n");
            }

            String fileName = "/Users/vinaythallapelly/Downloads/master_feed/prod_output_11" + fileCounter + ".impex";
            Files.write(Paths.get(fileName), sb.toString().getBytes(),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            System.out.println("IMPEX batch file written: " + fileName + " (records " + start + " to " + (end - 1) + ")");
            fileCounter++;
        }
    }

    /**
     * Builds FlexibleSearch queries in batches of FLEX_BATCH_SIZE.
     */
    private static void buildFlexibleSearchBatches(List<Map<String, String>> rows) throws IOException {
        int fileCounter = 1;
        int total = rows.size();

        for (int start = 0; start < total; start += FLEX_BATCH_SIZE) {
            int end = Math.min(start + FLEX_BATCH_SIZE, total);
            List<Map<String, String>> batch = rows.subList(start, end);

            String flexQuery = buildFlexibleSearch(batch);

            String fileName = "/Users/vinaythallapelly/Downloads/master_feed/prod_flexibleSearch_11" + fileCounter + ".txt";
            Files.write(Paths.get(fileName), flexQuery.getBytes(),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            System.out.println("FlexibleSearch batch file written: " + fileName + " (records " + start + " to " + (end - 1) + ")");
            fileCounter++;
        }
    }

    /**
     * Builds a FlexibleSearch query for given rows.
     */
    private static String buildFlexibleSearch(List<Map<String, String>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("SELECT {id}");

        if (rows.get(0).containsKey("oosDeactivationDate")) sb.append(", {oosProductAutoDeactivationDate}");
        if (rows.get(0).containsKey("oosDeactivation")) sb.append(", {oosProductAutoDeactivation}");

        sb.append(" FROM {Offer} WHERE {id} IN (");

        for (int i = 0; i < rows.size(); i++) {
            sb.append("'").append(rows.get(i).get("offerId")).append("'");
            if (i < rows.size() - 1) {
                sb.append(",");
            }
        }
        sb.append(")");
        return sb.toString();
    }
}