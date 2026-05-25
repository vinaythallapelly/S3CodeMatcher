package org;

import org.ahocorasick.trie.Emit;
import org.ahocorasick.trie.Trie;
import org.springframework.util.CollectionUtils;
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

public class FinalisedS3AhoCorasick {

    private static final String OUTPUT_DIR = "/Users/vinaythallapelly/S3Migration/output";
    private static final String OUTPUT_MISSED = "/Users/vinaythallapelly/S3Migration/output/missed";
    private static final List<String> ENVIRONMENTS = List.of("UAT", "DEV", "PROD");

    private static final String S3_RECEIPT_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3_receipts.csv";
    private static final String S3_DO_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3_doSlips.csv";
    private static final String S3_ACK_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3_ackSlips.csv";
    private static final String S3_CANCEL_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3_cancelSlips.csv";
    private static final String S3_RETURN_PATH = "/Users/vinaythallapelly/S3Migration/S3data/S3_returnSlips.csv";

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

    private static final Pattern ORDER_CODE_WITH_PREFIX = Pattern.compile("([A-Z]{1,2})([CS]\\d{10})");
    private static final Pattern ORDER_CODE_PLAIN = Pattern.compile("\\b[CS]\\d{10}\\b");

    private static final Set<String> allConsignmentCodes = new HashSet<>();
    private static final Map<String, String> allReturnSlips = new HashMap<>();
    private static final Map<String, String> allCancelSlips = new HashMap<>();

    public static void main(String[] args) throws Exception {
        Instant totalStart = Instant.now();
        Files.createDirectories(Paths.get(OUTPUT_DIR));
        Files.createDirectories(Paths.get(OUTPUT_MISSED));

        System.out.println("Loading ALL consignment codes and return/cancel slip mappings across ALL environments...");

        // Load ALL consignment codes from ALL environments
        for (String env : ENVIRONMENTS) {
            Set<String> envCodes = loadSet(CONSIGNMENT_CODE_PATHS.get(env));
            allConsignmentCodes.addAll(envCodes);
            System.out.println("\t  Loaded " + envCodes.size() + " consignment codes from: " + env);
        }
        System.out.println("\t  Total unique consignment codes across all environments: " + allConsignmentCodes.size());

        // Load ALL return slip mappings from ALL environments
        for (String env : ENVIRONMENTS) {
            Map<String, String> envReturnSlips = loadSlipMap(RETURN_URL_PATHS.get(env));
            allReturnSlips.putAll(envReturnSlips);
            System.out.println("\t  Loaded " + envReturnSlips.size() + " return slip mappings from: " + env);
        }
        System.out.println("\t  Total unique return slip mappings across all environments: " + allReturnSlips.size());

        // Load ALL cancel slip mappings from ALL environments
        for (String env : ENVIRONMENTS) {
            Map<String, String> envCancelSlips = loadSlipMap(CANCEL_URL_PATHS.get(env));
            allCancelSlips.putAll(envCancelSlips);
            System.out.println("\t Loaded " + envCancelSlips.size() + " cancel slip mappings from " + env);
        }
        System.out.println("\t Total unique cancel slip mappings across all environments: " + allCancelSlips.size());

        detectDuplicateConsignmentCodesAcrossEnv();

        // Process each environment for migration output
        for (String env : ENVIRONMENTS) {
            System.out.println("--------------------------------------------------");
            System.out.println("Starting migration processing for environment: " + env);
            Instant envStart = Instant.now();

            Set<String> consignmentCodes = loadSet(CONSIGNMENT_CODE_PATHS.get(env));
            Map<String, String> returnSlips = loadSlipMap(RETURN_URL_PATHS.get(env));
            Map<String, String> cancelSlips = loadSlipMap(CANCEL_URL_PATHS.get(env));
            if (!CollectionUtils.isEmpty(consignmentCodes)) {
                processGenericWithAho(env, S3_RECEIPT_PATH, consignmentCodes, RECEIPTS);
                processGenericWithAho(env, S3_DO_PATH, consignmentCodes, DO_SLIPS);
                processGenericWithAho(env, S3_ACK_PATH, consignmentCodes, ACK_SLIPS);
            } else {
                System.out.printf("Skipped Receipts, Do Slips, ACK Slips process for %s because we found zero consignment codes.%n", env);
            }
            if (!CollectionUtils.isEmpty(returnSlips)) {
                processReturnCancel(env, RETURN, S3_RETURN_PATH, returnSlips);
            } else {
                System.out.printf("Skipped Return Slips process for %s because we found zero slips found.%n", env);
            }
            if (!CollectionUtils.isEmpty(cancelSlips)) {
                processReturnCancel(env, CANCEL, S3_CANCEL_PATH, cancelSlips);
            } else {
                System.out.printf("Skipped Cancel Slips process for %s because we found zero slips found.%n", env);
            }

            Instant envEnd = Instant.now();
            System.out.println("Completed migration processing for environment: " + env);
            System.out.println("Time taken: " + Duration.between(envStart, envEnd).toSeconds() + " seconds..");
            System.out.println("--------------------------------------------------\n");
        }

        // Process missed files across ALL environments
        System.out.println("==================================================");
        System.out.println("Processing MISSED files across ALL environments...");
        System.out.println("==================================================");

        processMissedFiles(S3_ACK_PATH, ACK_SLIPS);
        processMissedFiles(S3_DO_PATH, DO_SLIPS);
        processMissedFiles(S3_RECEIPT_PATH, RECEIPTS);
        processMissedReturnCancelFiles(S3_RETURN_PATH, RETURN, allReturnSlips);
        processMissedReturnCancelFiles(S3_CANCEL_PATH, CANCEL, allCancelSlips);

        Instant totalEnd = Instant.now();
        System.out.println("All processing completed.");
        System.out.println("Total execution time: " + Duration.between(totalStart, totalEnd).toSeconds() + " seconds...");
    }

    // -------------------- CORE PROCESSING --------------------

    private static void processGenericWithAho(String env, String filePath, Set<String> consignmentCodes, String label) throws IOException {

        Instant start = Instant.now();

        System.out.printf("Processing %s for %s migration%n", label, env);

        List<String[]> lines = readCsv(filePath);
        System.out.printf("\t Total S3 lines in file: %d, and Consignment codes: %s%n", lines.size(), consignmentCodes.size());

        Trie trie = Trie.builder().onlyWholeWords().addKeywords(consignmentCodes).build();
        Set<String> matchedConsignmentCodes = new HashSet<>();
        Set<String> processedFiles = new HashSet<>();
        List<String> csvRows = new ArrayList<>();
        String path = "oldpath,newpath";
        csvRows.add(path);
        for (String[] row : lines) {
            handleRow(row, trie, env, label, matchedConsignmentCodes, processedFiles, csvRows);
        }

        writeLines(csvRows, envOutputPath(env, label));

        System.out.printf("\t Matched %s for migration: %d%n", label, matchedConsignmentCodes.size());
        List<String> missedConsignmentCodes = new ArrayList<>(consignmentCodes);
        missedConsignmentCodes.removeAll(matchedConsignmentCodes);
        System.out.printf("\t Not found %s, in S3 for this many consignments: %d%n", label, missedConsignmentCodes.size());
        writeLines(missedConsignmentCodes, envMissedOutputPath(env, label));

        System.out.printf("\t File processed with entries: %d%n", processedFiles.size());
        System.out.printf("%s migration processing done in %d seconds...%n%n",
                label, Duration.between(start, Instant.now()).toSeconds());
    }

    private static void handleRow(String[] row, Trie trie, String env, String label, Set<String> matchedConsignmentCodes, Set<String> processedFiles, List<String> csvRows) {
        for (String col : row) {
            String fileName = col.trim();

            if (processedFiles.contains(fileName)) {
                return; // file already handled → exit row
            }

            Collection<Emit> emits = trie.parseText(fileName);
            if (emits.isEmpty()) {
                continue; // safe to use one continue inside here
            }

            for (Emit emit : emits) {
                try {
                    csvRows.add(buildCsvRow(env, label, fileName));
                    matchedConsignmentCodes.add(emit.getKeyword());
                }
                catch (Exception e){
                    System.out.println("Exception occurred processing this file: " + fileName);
                }
            }
            processedFiles.add(fileName);
            return; // row processed → exit
        }
    }

    private static void processReturnCancel(String env, String label, String s3Path, Map<String, String> slipMap) throws IOException {
        Instant start = Instant.now();
        List<String> rows = new ArrayList<>();
        String path = "oldpath,newpath";
        rows.add(path);
        Set<String> processedFiles = new HashSet<>();
        Set<String> matchedConsignmentCodes = new HashSet<>();

        List<String> s3Lines = Files.readAllLines(Paths.get(s3Path));
        System.out.println("Processing " + label + " for " + env + " migration");
        System.out.printf("\t Total S3 lines in file: %d, and %s: %d%n",
                s3Lines.size(), label, slipMap.size());

        if (!ObjectUtils.isEmpty(slipMap)) {
            for (String fileName : s3Lines) {
                try {
                    String trimmedFileName = fileName.trim();
                    if (processedFiles.contains(trimmedFileName)) {
                        continue;
                    }

                    String consignmentCode = slipMap.get(trimmedFileName);
                    if (consignmentCode != null) {
                        rows.add(buildCsvRow(env, label, trimmedFileName, consignmentCode));
                        matchedConsignmentCodes.add(consignmentCode);
                        processedFiles.add(trimmedFileName);
                    }
                }
                catch (Exception e){
                    System.out.println("Exception occurred processing: " + fileName);
                }
            }
        }

        // Write matched results
        writeLines(rows, envOutputPath(env, label));
        System.out.printf("\t Matched %s for migration: %d%n", label, matchedConsignmentCodes.size());

        // Compute missed slips (key,value format)
        List<String> missedKeyValuePairs = slipMap.entrySet().stream()
                .filter(e -> !matchedConsignmentCodes.contains(e.getValue()))
                .map(e -> e.getKey() + "," + e.getValue())
                .toList();

        System.out.printf("\t Not found %s, in S3 for this many consignments: %d%n",
                label, missedKeyValuePairs.size());

        // Write missed key,value pairs
        writeLines(missedKeyValuePairs, envMissedOutputPath(env, label));

        System.out.printf("\t File processed with entries: %d%n", processedFiles.size());
        System.out.printf("%s migration processing done in %d seconds...%n%n",
                label, Duration.between(start, Instant.now()).toSeconds());
    }

    // -------------------- MISSED FILES PROCESSING --------------------

    private static void processMissedFiles(String s3FilePath, String label) throws IOException {
        Instant start = Instant.now();
        System.out.println("Processing MISSED " + label + " across ALL environments...");

        List<String[]> lines = readCsv(s3FilePath);
        System.out.println("\t Total S3 " + label + " files: " + lines.size());

        Trie trie = Trie.builder().onlyWholeWords().addKeywords(FinalisedS3AhoCorasick.allConsignmentCodes).build();
        Set<String> missedFiles = new HashSet<>();

        for (String[] row : lines) {
            for (String col : row) {
                String fileName = col.trim();
                Collection<Emit> emits = trie.parseText(col);
                if (emits.isEmpty()) {
                    missedFiles.add(fileName);
                }
            }
        }

        if (!missedFiles.isEmpty()) {
            List<String> missedLines = new ArrayList<>();
            missedLines.add("Missed_File");
            missedLines.addAll(missedFiles);
            writeLines(missedLines, OUTPUT_MISSED + "/S3_Missed_" + label + ".csv");
            System.out.printf("\t Found %d missed %s files...%n", missedFiles.size(), label);
        } else {
            System.out.println("\t No missed " + label + " files found");
        }

        System.out.println("Missed " + label + " processing done in " + Duration.between(start, Instant.now()).toSeconds() + " seconds\n");
    }

    private static void processMissedReturnCancelFiles(String s3FilePath, String label, Map<String, String> allSlipMappings) throws IOException {
        Instant start = Instant.now();
        System.out.println("Processing MISSED " + label + " across ALL environments...");

        List<String> s3Lines = Files.readAllLines(Paths.get(s3FilePath));
        System.out.println("\t Total S3 " + label + " files: " + s3Lines.size());

        Set<String> missedFiles = new HashSet<>();

        for (String fileName : s3Lines) {
            String trimmedFileName = fileName.trim();
            if (!allSlipMappings.containsKey(trimmedFileName)) {
                missedFiles.add(trimmedFileName);
            }
        }

        if (!missedFiles.isEmpty()) {
            List<String> missedLines = new ArrayList<>();
            missedLines.add("Missed_File");
            missedLines.addAll(missedFiles);
            writeLines(missedLines, OUTPUT_MISSED + "/S3_Missed_" + label + ".csv");
            System.out.println("\t Found " + missedFiles.size() + " missed " + label + " files");
        } else {
            System.out.println("\t No missed " + label + " files found");
        }

        System.out.println("Missed " + label + " processing done in " + Duration.between(start, Instant.now()).toSeconds() + " seconds\n");
    }

    private static void detectDuplicateConsignmentCodesAcrossEnv() {
        System.out.println("--------------------------------------------------");
        System.out.println("Starting " + "detectDuplicateConsignmentCodesAcrossEnv" + "...");
        try {
            Map<String, Set<String>> envToCodes = loadAllEnvironmentCodes();
            Map<String, Trie> envTries = buildEnvironmentTries(envToCodes);
            Map<String, List<String>> codeToEnvs = findDuplicateCodes(envToCodes, envTries);

            writeDuplicateCodesToFile(codeToEnvs);
            logDuplicatesFound(codeToEnvs);
            System.out.println("Completed " + "detectDuplicateConsignmentCodesAcrossEnv");
            System.out.println("--------------------------------------------------\n");
        }catch (Exception exception){
            System.out.println("Exception occurred while finding duplicate codes: " + exception.getMessage());
        }
    }

    private static Map<String, Set<String>> loadAllEnvironmentCodes() throws IOException {
        Map<String, Set<String>> envToCodes = new HashMap<>();
        for (String env : ENVIRONMENTS) {
            Set<String> codes = loadSet(CONSIGNMENT_CODE_PATHS.get(env));
            envToCodes.put(env, codes);
        }
        return envToCodes;
    }

    private static Map<String, Trie> buildEnvironmentTries(Map<String, Set<String>> envToCodes) {
        Map<String, Trie> envTries = new HashMap<>();
        for (Map.Entry<String, Set<String>> entry : envToCodes.entrySet()) {
            Trie trie = Trie.builder().onlyWholeWords().addKeywords(entry.getValue()).build();
            envTries.put(entry.getKey(), trie);
        }
        return envTries;
    }

    private static Map<String, List<String>> findDuplicateCodes(Map<String, Set<String>> envToCodes,
                                                                Map<String, Trie> envTries) {
        Map<String, List<String>> codeToEnvs = new HashMap<>();

        for (String envA : ENVIRONMENTS) {
            Set<String> codesForEnvA = envToCodes.get(envA);
            if (codesForEnvA == null) {
                continue;
            }

            for (String code : codesForEnvA) {
                checkCodeInOtherEnvironments(code, envA, envTries, codeToEnvs);
            }
        }

        return codeToEnvs;
    }

    private static void checkCodeInOtherEnvironments(String code, String sourceEnv,
                                                     Map<String, Trie> envTries,
                                                     Map<String, List<String>> codeToEnvs) {
        for (String targetEnv : ENVIRONMENTS) {
            if (!sourceEnv.equals(targetEnv)) {
                checkIfCodeExistsInEnvironment(code, sourceEnv, targetEnv, envTries, codeToEnvs);
            }
        }
    }

    private static void checkIfCodeExistsInEnvironment(String code, String sourceEnv, String targetEnv,
                                                       Map<String, Trie> envTries,
                                                       Map<String, List<String>> codeToEnvs) {
        Trie targetTrie = envTries.get(targetEnv);
        if (targetTrie != null) {
            Collection<Emit> emits = targetTrie.parseText(code);
            if (!emits.isEmpty()) {
                addDuplicateCode(code, sourceEnv, targetEnv, codeToEnvs);
            }
        }
    }

    private static void addDuplicateCode(String code, String envA, String envB,
                                         Map<String, List<String>> codeToEnvs) {
        codeToEnvs.computeIfAbsent(code, k -> new ArrayList<>()).add(envA);
        List<String> envList = codeToEnvs.get(code);
        if (!envList.contains(envB)) {
            envList.add(envB);
        }
    }

    private static void writeDuplicateCodesToFile(Map<String, List<String>> codeToEnvs) throws IOException {
        List<String> output = new ArrayList<>();
        output.add("ConsignmentCode,Environments");

        for (Map.Entry<String, List<String>> entry : codeToEnvs.entrySet()) {
            String envs = entry.getValue().stream()
                    .distinct()
                    .sorted()
                    .collect(Collectors.joining("|"));
            output.add(entry.getKey() + "," + envs);
        }

        String outFile = OUTPUT_DIR + "/DuplicateConsignmentCodesAcrossEnvs.csv";
        writeLines(output, outFile);
    }

    private static void logDuplicatesFound(Map<String, List<String>> codeToEnvs) {
        int duplicateCount = codeToEnvs.size();
        System.out.println("\tFound " + duplicateCount + " duplicate consignment codes across environments");
        System.out.println("\tDuplicates written to: " + OUTPUT_DIR + "/DuplicateConsignmentCodesAcrossEnvs.csv");
    }

    // -------------------- UTILITIES --------------------

    private static Set<String> loadSet(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            System.out.println("\t [WARN] File not found : " + filePath + " → Skipping...");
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
            System.out.println("\t [WARN] File not found: " + filePath + " → Skipping.");
            return Collections.emptyMap();
        }
        return Files.readAllLines(path).stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(line -> line.split(",", 2))
                .filter(parts -> parts.length == 2)
                .collect(Collectors.toMap(
                        parts -> parts[0],
                        parts -> parts[1],
                        (a, b) -> a
                ));
    }

    private static List<String[]> readCsv(String path) throws IOException {
        if (!Files.exists(Paths.get(path))) {
            System.out.println("\t [WARN] File not found: " + path + " → Skipping.");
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
            System.out.println("\t [INFO] Skipping file generation for " + filePath + " (no data).");
            return;
        }
        Path path = Paths.get(filePath);
        Files.createDirectories(path.getParent());
        Files.write(path, lines, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        System.out.println("\t [INFO] Written " + lines.size() + " rows to " + filePath);
    }

    private static String envOutputPath(String env, String name) {
        return String.format("%s/S3_%s_%s.csv", OUTPUT_DIR, env, name);
    }

    private static String envMissedOutputPath(String env, String name) {
        return String.format("%s/%s_MISSED_%s.csv", OUTPUT_MISSED, env, name);
    }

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
        assert formattedDate != null;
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
        Matcher matcher = ORDER_CODE_WITH_PREFIX.matcher(fileName);
        if (matcher.find()) {
            return matcher.group(2); // always return code directly
        }

        matcher = ORDER_CODE_PLAIN.matcher(fileName);
        if (matcher.find()) {
            return matcher.group();
        }

        return "UNKNOWN";
    }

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