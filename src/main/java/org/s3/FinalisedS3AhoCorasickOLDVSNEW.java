package org.s3;

import org.ahocorasick.trie.Emit;
import org.ahocorasick.trie.Trie;
import org.springframework.util.ObjectUtils;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.text.DateFormatSymbols;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class FinalisedS3AhoCorasickOLDVSNEW {

    private static final String OUTPUT_DIR = "/Users/vinaythallapelly/S3Migration/output";
    private static final String OUTPUT_MISSED = "/Users/vinaythallapelly/S3Migration/output/missed";
    private static final List<String> ENVIRONMENTS = List.of("UAT", "DEV", "PROD");

    private static final String S3_RECEIPT_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3receipts.csv";
    private static final String S3_DO_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3doSlips.csv";
    private static final String S3_ACK_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3ackSlips.csv";
    private static final String S3_CANCEL_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3cancelSlips.csv";
    private static final String S3_RETURN_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3returnSlips.csv";

    private static final Map<String, String> CONSIGNMENT_CODE_PATHS = Map.of(
            "PROD", "/Users/vinaythallapelly/S3Migration/EnvData/PROD_CONSIGNMENT_CODES.csv",
            "UAT", "/Users/vinaythallapelly/S3Migration/EnvData/UAT_CONSIGNMENT_CODES.csv",
            "DEV", "/Users/vinaythallapelly/S3Migration/EnvData/DEV_CONSIGNMENT_CODES.csv"
    );

    private static final Map<String, String> RETURN_URL_PATHS = Map.of(
            "PROD", "/Users/vinaythallapelly/S3Migration/EnvData/PROD_RETURN_SLIPS.csv",
            "UAT", "/Users/vinaythallapelly/S3Migration/EnvData/UAT_RETURN_SLIPS.csv",
            "DEV", "/Users/vinaythallapelly/S3Migration/EnvData/DEV_RETURN_SLIPS.csv"
    );

    private static final Map<String, String> CANCEL_URL_PATHS = Map.of(
            "PROD", "/Users/vinaythallapelly/S3Migration/EnvData/PROD_CANCEL_SLIPS.csv",
            "UAT", "/Users/vinaythallapelly/S3Migration/EnvData/UAT_CANCEL_SLIPS.csv",
            "DEV", "/Users/vinaythallapelly/S3Migration/EnvData/DEV_CANCEL_SLIPS.csv"
    );

    private static final String RECEIPTS = "receipts";
    private static final String DO_SLIPS = "doSlips";
    private static final String ACK_SLIPS = "ackSlips";
    private static final String RETURN = "returnSlips";
    private static final String CANCEL = "cancelSlips";

    public static void main(String[] args) throws Exception {
        Instant totalStart = Instant.now();
        Files.createDirectories(Paths.get(OUTPUT_DIR));
        Files.createDirectories(Paths.get(OUTPUT_MISSED));

        detectDuplicateConsignmentCodesAcrossEnv();

        for (String env : ENVIRONMENTS) {
            System.out.println("--------------------------------------------------");
            System.out.println("Starting processing for environment: " + env);
            Instant envStart = Instant.now();

            Set<String> consignmentCodes = loadSet(CONSIGNMENT_CODE_PATHS.get(env));

            processGenericWithAho(env, S3_RECEIPT_PATH, consignmentCodes, RECEIPTS);
            processGenericWithAho(env, S3_DO_PATH, consignmentCodes, DO_SLIPS);
            processGenericWithAho(env, S3_ACK_PATH, consignmentCodes, ACK_SLIPS);
            Map<String, String> returnSlips = loadSlipMap(RETURN_URL_PATHS.get(env));
            Map<String, String> cancelSlips = loadSlipMap(CANCEL_URL_PATHS.get(env));
            processReturnCancel(env, RETURN, S3_RETURN_PATH, returnSlips);
            processReturnCancel(env, CANCEL, S3_CANCEL_PATH, cancelSlips);

            Instant envEnd = Instant.now();
            System.out.println("Completed processing for environment: " + env);
            System.out.println("Time taken: " + Duration.between(envStart, envEnd).toSeconds() + " seconds");
            System.out.println("--------------------------------------------------\n");
        }

        Instant totalEnd = Instant.now();
        System.out.println("All environment processing completed.");
        System.out.println("Total execution time: " + Duration.between(totalStart, totalEnd).toSeconds() + " seconds");
    }

    // -------------------- CORE PROCESSING --------------------

    // ------------------------
    // RECEIPTS / DO SLIPS / ACK SLIPS
    // ------------------------
    private static void processGenericWithAho(String env, String filePath, Set<String> consignmentCodes, String label) throws IOException {
        Instant start = Instant.now();
        System.out.println("Processing " + label + " for " + env);

        List<String[]> lines = readCsv(filePath);
        System.out.println("\tTotal S3 lines in file: " + lines.size());

        Trie trie = Trie.builder().onlyWholeWords().addKeywords(consignmentCodes).build();

        Set<String> matchedConsignmentCodes = new HashSet<>();
        List<String> csvRows = new ArrayList<>();

        for (String[] row : lines) {
            for (String col : row) {
                Collection<Emit> emits = trie.parseText(col);
                if (!emits.isEmpty()) {
                    for (Emit emit : emits) {
                        String fileName = col.trim();
                        String csvRow = buildCsvRow(env, label, fileName);
                        csvRows.add(csvRow);
                        matchedConsignmentCodes.add(emit.getKeyword());
                    }
                    break;
                }
            }
        }

        writeLines(csvRows, envOutputPath(env, label));
        System.out.println("\tMatched " + label + ": " + matchedConsignmentCodes.size());
        System.out.println(label + " processing done in " + Duration.between(start, Instant.now()).toSeconds() + " seconds\n");
    }

    // ------------------------
    // RETURN / CANCEL
    // ------------------------
    private static void processReturnCancel(String env, String label, String s3Path, Map<String, String> slipMap) throws IOException {
        List<String> rows = new ArrayList<>();

        List<String> s3Lines = Files.readAllLines(Paths.get(s3Path));
        if(!ObjectUtils.isEmpty(slipMap)) {
            for (String fileName : s3Lines) {

                String consignmentCode = slipMap.get(fileName);
                if (consignmentCode == null) {
                    System.out.println("[WARN] No consignment found for slip: " + fileName);
                    continue;
                }

                rows.add(buildCsvRow(env, label, fileName, consignmentCode));
            }
        }

        writeLines(rows, envOutputPath(env, label));
    }

    // -------------------- PATH BUILDERS --------------------

    private static String buildCsvRow(String env, String label, String fileName) {
        return buildCsvRow(env, label, fileName, null);
    }

    private static String buildCsvRow(String env, String label, String fileName, String consignmentCodeOverride) {
        // Old path
        String oldPath;
        switch (label) {
            case ACK_SLIPS -> oldPath = "pdf/invoicereports/" + fileName;
            case DO_SLIPS -> oldPath = "pdf/deliveryreports/" + fileName;
            case RECEIPTS -> oldPath = "pdf/productreceipts/" + fileName;
            case RETURN -> oldPath = "pdf/returnslips/" + fileName;
            case CANCEL -> oldPath = "pdf/cancelledslips/" + fileName;
            default -> oldPath = "pdf/others/" + fileName;
        }

        // Determine order code
        String orderCode = (consignmentCodeOverride != null) ? extractOrderCode(consignmentCodeOverride) : extractOrderCode(fileName);

        String formattedDate;
        // Extract date
        if(label.equals(RETURN) || label.equals(CANCEL)){
            formattedDate = extractDate(consignmentCodeOverride, true);
        }else {
            formattedDate = extractDate(fileName, true);
        }
        String[] parts = formattedDate.split("/");
        String year = parts[0];
        String month = parts[1];
        String day = parts[2];

        // Build new path
        String newPath = String.format("%s/%s/%s/%s/%s/%s",
                env.toLowerCase(),
                year,
                month,
                day,
                orderCode,
                fileName
        );

        return oldPath + "," + newPath;
    }

    private static String extractOrderCode(String fileName) {
        // Match any alphanumeric sequence containing C or S + 10 digits
        Pattern p = Pattern.compile("([A-Z]{1,2})([CS]\\d{10})");
        Matcher m = p.matcher(fileName);
        if (m.find()) {
            String prefix = m.group(1);   // e.g. "NS", "DC", "C"
            String code   = m.group(2);   // e.g. "S2505090004", "C2304040105"

            // Adjust: if prefix length = 2 (like NS/DC), strip first char
            if (prefix.length() == 2) {
                return code;  // already correct
            } else {
                return code;  // direct match
            }
        }

        // Fallback: directly try plain order code pattern
        Pattern p2 = Pattern.compile("\\b[CS]\\d{10}\\b");
        Matcher m2 = p2.matcher(fileName);
        if (m2.find()) {
            return m2.group();
        }

        return "UNKNOWN";
    }

    // -------------------- UTILITIES --------------------

    private static void detectDuplicateConsignmentCodesAcrossEnv() throws IOException {
        System.out.println("--------------------------------------------------");
        System.out.println("Starting duplicate and unique consignment code detection across environments...");

        Map<String, Set<String>> envToCodes = new HashMap<>();
        for (String env : ENVIRONMENTS) {
            Set<String> codes = loadSet(CONSIGNMENT_CODE_PATHS.get(env));
            envToCodes.put(env, codes);
            System.out.printf("\tLoaded %d codes for environment: %s%n", codes.size(), env);
        }

        Map<String, Trie> envTries = new HashMap<>();
        for (Map.Entry<String, Set<String>> entry : envToCodes.entrySet()) {
            Trie trie = Trie.builder().onlyWholeWords().addKeywords(entry.getValue()).build();
            envTries.put(entry.getKey(), trie);
        }

        Set<String> duplicates = new HashSet<>();
        Map<String, List<String>> codeToEnvs = new HashMap<>();

        for (String envA : ENVIRONMENTS) {
            for (String code : envToCodes.get(envA)) {
                for (String envB : ENVIRONMENTS) {
                    if (!envA.equals(envB)) {
                        Collection<Emit> emits = envTries.get(envB).parseText(code);
                        if (!emits.isEmpty()) {
                            duplicates.add(code);
                            codeToEnvs.computeIfAbsent(code, k -> new ArrayList<>()).add(envA);
                            codeToEnvs.get(code).add(envB);
                        }
                    }
                }
            }
        }

        List<String> output = new ArrayList<>();
        output.add("ConsignmentCode,Environments");
        for (Map.Entry<String, List<String>> entry : codeToEnvs.entrySet()) {
            String code = entry.getKey();
            String envs = entry.getValue().stream().distinct().sorted().collect(Collectors.joining("|"));
            output.add(code + "," + envs);
        }

        String outFile = OUTPUT_DIR + "/DuplicateConsignmentCodesAcrossEnvs.csv";
        writeLines(output, outFile);

        System.out.printf("\tFound %d duplicate consignment codes across environments.%n", duplicates.size());
        System.out.println("\tDuplicates written to: " + outFile);
        System.out.println("--------------------------------------------------\n");
    }

    private static Set<String> loadSet(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            System.out.println("\t[WARN] File not found: " + filePath + " → Skipping.");
            return Collections.emptySet();
        }
        return Files.readAllLines(path).stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    private static Map<String, String> loadSlipMap(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            System.out.println("\t[WARN] File not found: " + filePath + " → Skipping.");
            return Collections.emptyMap();
        }
        return Files.readAllLines(path).stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(line -> line.split(",", 2))
                .filter(parts -> parts.length == 2)
                .collect(Collectors.toMap(
                        parts -> parts[0],   // slipUrl
                        parts -> parts[1],   // consignmentCode
                        (a, b) -> a
                ));
    }

    private static List<String[]> readCsv(String path) throws IOException {
        if (!Files.exists(Paths.get(path))) {
            System.out.println("\t[WARN] File not found: " + path + " → Skipping.");
            return Collections.emptyList();
        }
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            List<String[]> lines = new ArrayList<>();
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    lines.add(line.split(","));
                }
            }
            return lines;
        }
    }

    private static void writeLines(List<String> lines, String filePath) throws IOException {
        if (lines == null || lines.isEmpty()) {
            System.out.println("\t[INFO] Skipping file generation for " + filePath + " (no data).");
            return;
        }
        Path path = Paths.get(filePath);
        Files.createDirectories(path.getParent());
        Files.write(path, lines, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        System.out.println("\t[INFO] Written " + lines.size() + " rows to " + filePath);
    }

    private static String envOutputPath(String env, String name) {
        return String.format("%s/S3_%s_%s.csv", OUTPUT_DIR, env, name);
    }

    /**
     * Extracts a date (yyyy/MMM/dd or yyyy/MM/dd) from a filename/code that contains YYMMDD.
     *
     * Supported formats:
     *  - C2404300001
     *  - NC2404300001
     *  - CustomerAcknowledgementSlip-DC2410270228.pdf
     *  - DeliveryOrder-DC2304040105-2013-A.pdf
     *
     * @param filename      input string (filename or code)
     * @param useMonthName  true → month as full name (e.g. April), false → numeric month
     * @return extracted date string, or "Unknown file format: ..." if not found
     */
    public static String extractDate(String filename, boolean useMonthName) {
        if (filename == null) return null;

        // Look for YYMMDD pattern after a 1–2 letter prefix (C, NC, DC, HC, etc.)
        Pattern codePattern = Pattern.compile("[A-Z]{1,2}(\\d{2})(\\d{2})(\\d{2})");
        Matcher codeMatcher = codePattern.matcher(filename);

        if (codeMatcher.find()) {
            String year = "20" + codeMatcher.group(1); // YY → YYYY
            String month = codeMatcher.group(2);
            String day = codeMatcher.group(3);
            return formatYearMonthDay(year, month, day, useMonthName);
        }

        return "Unknown file format: " + filename;
    }

    private static String formatYearMonthDay(String year, String month, String day, boolean useMonthName) {
        if (useMonthName) {
            int monthIndex = Integer.parseInt(month);
            String monthName = new DateFormatSymbols().getMonths()[monthIndex - 1];
            return year + "/" + monthName + "/" + day;
        } else {
            return year + "/" + month + "/" + day;
        }
    }
}
