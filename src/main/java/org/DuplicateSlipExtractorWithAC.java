package org;

import org.ahocorasick.trie.Emit;
import org.ahocorasick.trie.Trie;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class DuplicateSlipExtractorWithAC {

    private static final String DUPLICATE_CONSIGNMENT_FILE =
            "/Users/vinaythallapelly/S3Migration/output/DuplicateConsignmentCodesAcrossEnvs.csv";

    private static final String RECEIPT_FILE =
            "/Users/vinaythallapelly/S3Migration/S3data/S3_receipts.csv";
    private static final String DO_FILE =
            "/Users/vinaythallapelly/S3Migration/S3data/S3_doSlips.csv";
    private static final String ACK_FILE =
            "/Users/vinaythallapelly/S3Migration/S3data/S3_ackSlips.csv";

    private static final String OUTPUT_DIR =
            "/Users/vinaythallapelly/S3Migration/output";

    public static void main(String[] args) throws Exception {
        Files.createDirectories(Paths.get(OUTPUT_DIR));

        // 1. Load duplicate consignment codes
        List<String> duplicateConsignments = Files.readAllLines(Paths.get(DUPLICATE_CONSIGNMENT_FILE)).stream()
                .skip(1) // skip header
                .map(line -> line.split(",")[0].trim()) // first column is consignment code
                .filter(s -> !s.isEmpty())
                .toList();

        System.out.println("Loaded " + duplicateConsignments.size() + " duplicate consignment codes.");

        // 2. Build Aho-Corasick trie
        Trie.TrieBuilder builder = Trie.builder().onlyWholeWords();
        for (String cons : duplicateConsignments) {
            builder.addKeyword(cons);
        }
        Trie trie = builder.build();

        // 3. Process slips
        processSlipFile(RECEIPT_FILE, "DuplicateReceipts.csv", trie);
        processSlipFile(DO_FILE, "DuplicateDoSlips.csv", trie);
        processSlipFile(ACK_FILE, "DuplicateAckSlips.csv", trie);

        System.out.println("All done! Duplicate slip files created.");
    }

    private static void processSlipFile(String inputFile, String outputFile, Trie trie) throws IOException {
        Path inPath = Paths.get(inputFile);
        if (!Files.exists(inPath)) {
            System.out.println("[WARN] File not found: " + inputFile);
            return;
        }

        Path outPath = Paths.get(OUTPUT_DIR, outputFile);
        try (BufferedReader reader = Files.newBufferedReader(inPath);
             BufferedWriter writer = Files.newBufferedWriter(outPath,
                     StandardOpenOption.CREATE,
                     StandardOpenOption.TRUNCATE_EXISTING)) {

            String line;
            int matchCount = 0;
            while ((line = reader.readLine()) != null) {
                Collection<Emit> emits = trie.parseText(line);
                if (!emits.isEmpty()) {
                    writer.write(line);
                    writer.newLine();
                    matchCount++;
                }
            }
            System.out.println("[" + outputFile + "] matched " + matchCount + " rows.");
        }
    }
}
