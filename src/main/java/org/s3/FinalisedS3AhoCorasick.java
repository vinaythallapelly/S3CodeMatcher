package org.s3;

import org.ahocorasick.trie.Emit;
import org.ahocorasick.trie.Trie;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class FinalisedS3AhoCorasick {

    private static final String OUTPUT_DIR = "/Users/vinaythallapelly/S3Migration/output";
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

    private static final String RETURN = "return";
    private static final String CANCEL = "cancel";
    private static final String OLD_S3_FOLDER = "";

    public static void main(String[] args) throws Exception {
        Instant totalStart = Instant.now();
        Files.createDirectories(Paths.get(OUTPUT_DIR));

        detectDuplicateConsignmentCodesAcrossEnv();

        for (String env : ENVIRONMENTS) {
            System.out.println("--------------------------------------------------");
            System.out.println("Starting processing for environment: " + env);
            Instant envStart = Instant.now();

            Set<String> consignmentCodes = loadSet(CONSIGNMENT_CODE_PATHS.get(env));
            Map<String, String> returnSlips = loadSlipMap(RETURN_URL_PATHS.get(env));
            Map<String, String> cancelSlips = loadSlipMap(CANCEL_URL_PATHS.get(env));

            processGenericWithAho(env, S3_RECEIPT_PATH, consignmentCodes, "receipts");
            processGenericWithAho(env, S3_DO_PATH, consignmentCodes, "doSlips");
            processGenericWithAho(env, S3_ACK_PATH, consignmentCodes, "ackSlips");
            processReturnCancel(env, returnSlips, RETURN);
            processReturnCancel(env, cancelSlips, CANCEL);

            Instant envEnd = Instant.now();
            System.out.println("Completed processing for environment: " + env);
            System.out.println("Time taken: " + Duration.between(envStart, envEnd).toSeconds() + " seconds");
            System.out.println("--------------------------------------------------\n");
        }

        Instant totalEnd = Instant.now();
        System.out.println("All environment processing completed.");
        System.out.println("Total execution time: " + Duration.between(totalStart, totalEnd).toSeconds() + " seconds");
    }

    private static void processGenericWithAho(String env, String filePath, Set<String> consignmentCodes, String label) throws IOException {
        Instant start = Instant.now();
        System.out.println("Processing " + label + " for " + env);
        System.out.println("\tTotal consignment codes: " + consignmentCodes.size());

        List<String[]> lines = readCsv(filePath);
        System.out.println("\tTotal S3 lines in file: " + lines.size());

        List<String> sortedConsignmentCodes = new ArrayList<>(consignmentCodes);
        sortedConsignmentCodes.sort(Comparator.reverseOrder());

        Map<String, Integer> codeToPriority = new HashMap<>();
        for (int i = 0; i < sortedConsignmentCodes.size(); i++) {
            codeToPriority.put(sortedConsignmentCodes.get(i), i);
        }

        Set<String> matchedConsignmentCodes = new HashSet<>();
        List<String> matchedRows = new ArrayList<>();
        Map<String, String> rowToCode = new HashMap<>();
        Set<String> seenRows = new HashSet<>();

        Trie trie = Trie.builder().onlyWholeWords().addKeywords(consignmentCodes).build();

        for (String[] row : lines) {
            String joinedRow = String.join(",", row);
            if (seenRows.contains(joinedRow)) continue;
            seenRows.add(joinedRow);

            for (String col : row) {
                Collection<Emit> emits = trie.parseText(col);
                if (!emits.isEmpty()) {
                    for (Emit emit : emits) {
                        String code = emit.getKeyword();
                        matchedConsignmentCodes.add(code);
                        rowToCode.put(joinedRow, code);
                    }
                    matchedRows.add(joinedRow);
                    break;
                }
            }
        }

        matchedRows.sort((a, b) -> {
            int indexA = codeToPriority.getOrDefault(rowToCode.getOrDefault(a, ""), Integer.MAX_VALUE);
            int indexB = codeToPriority.getOrDefault(rowToCode.getOrDefault(b, ""), Integer.MAX_VALUE);
            return Integer.compare(indexA, indexB);
        });

        writeLines(matchedRows, envOutputPath(env, label));
        System.out.println("\tMatched " + label + ": " + matchedConsignmentCodes.size());

        List<String> missed = consignmentCodes.stream()
                .filter(code -> !matchedConsignmentCodes.contains(code))
                .sorted()
                .toList();

        writeLines(missed, envOutputPath(env, "Missed_" + label));
        System.out.println("\tMissed consignment codes: " + missed.size());

        System.out.println(label + " processing done in " + Duration.between(start, Instant.now()).toSeconds() + " seconds\n");
    }

    private static void processReturnCancel(String env, Map<String, String> envReturnCancelUrls, String label) throws IOException {
        Instant start = Instant.now();
        System.out.println("Processing " + label + " slips for " + env);

        // Load only the required S3 set
        Set<String> s3ReturnSlips = Collections.emptySet();
        Set<String> s3CancelSlips = Collections.emptySet();

        if (RETURN.equalsIgnoreCase(label)) {
            s3ReturnSlips = loadSet(S3_RETURN_PATH);
        } else if (CANCEL.equalsIgnoreCase(label)) {
            s3CancelSlips = loadSet(S3_CANCEL_PATH);
        }

        // Buckets for results (now storing slipUrl + consignmentCode together)
        List<String> envReturnMatched = new ArrayList<>();
        List<String> envReturnMissed = new ArrayList<>();
        List<String> envCancelMatched = new ArrayList<>();
        List<String> envCancelMissed = new ArrayList<>();
        List<String> unknownUrls = new ArrayList<>();

        for (Map.Entry<String, String> entry : envReturnCancelUrls.entrySet()) {
            String url = entry.getKey();
            String consignmentCode = entry.getValue();
            String row = url + "," + consignmentCode; // prepare 2-column CSV row

            if (RETURN.equalsIgnoreCase(label) && url.contains(RETURN)) {
                if (s3ReturnSlips.contains(url)) {
                    envReturnMatched.add(row);
                } else {
                    envReturnMissed.add(row);
                }
            } else if (CANCEL.equalsIgnoreCase(label) && url.contains(CANCEL)) {
                if (s3CancelSlips.contains(url)) {
                    envCancelMatched.add(row);
                } else {
                    envCancelMissed.add(row);
                }
            } else if (!url.contains(RETURN) && !url.contains(CANCEL)) {
                unknownUrls.add(row);
            }
        }

        // Write outputs only for selected label
        if (RETURN.equalsIgnoreCase(label)) {
            writeLines(envReturnMatched, envOutputPath(env, "returnSlips"));
            writeLines(envReturnMissed, envOutputPath(env, "Missed_ReturnSlips"));

            System.out.println("\tMatched return URLs: " + envReturnMatched.size());
            System.out.println("\tMissed return URLs: " + envReturnMissed.size());
        } else if (CANCEL.equalsIgnoreCase(label)) {
            writeLines(envCancelMatched, envOutputPath(env, "cancelSlips"));
            writeLines(envCancelMissed, envOutputPath(env, "Missed_CancelSlips"));

            System.out.println("\tMatched cancel URLs: " + envCancelMatched.size());
            System.out.println("\tMissed cancel URLs: " + envCancelMissed.size());
        }

        if (!unknownUrls.isEmpty()) {
            writeLines(unknownUrls, envOutputPath(env, "UnknownReturnCancelUrls"));
            System.out.println("\tUnknown URLs: " + unknownUrls.size());
        }

        System.out.println(label + " processing done in " +
                Duration.between(start, Instant.now()).toSeconds() + " seconds\n");
    }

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
                .map(line -> line.split(",", 2)) // split into 2 parts
                .filter(parts -> parts.length == 2)
                .collect(Collectors.toMap(
                        parts -> parts[0],   // slipUrl
                        parts -> parts[1],   // consignmentCode
                        (a, b) -> a          // in case of duplicate URLs, keep first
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
            // Skip creating file if no data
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
}
