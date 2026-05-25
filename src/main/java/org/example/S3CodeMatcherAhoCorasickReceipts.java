package org.example;

import org.ahocorasick.trie.Emit;
import org.ahocorasick.trie.Trie;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.*;

public class S3CodeMatcherAhoCorasickReceipts {
    private static final String RECEIPT_PATH = "/Users/vinaythallapelly/Downloads/S3ReceiptsJava.csv";

    public static void main(String[] args) throws Exception {

        List<String> s3Urls = new ArrayList<>();
        Set<String> consignmentCodes = new HashSet<>();

        // Step 1: Read CSV
        try (BufferedReader br = new BufferedReader(new FileReader(RECEIPT_PATH))) {
            String line;
            long lineNumber = 0;

            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length < 3) continue;

                String s3Url = parts[0].trim();
                String s3Url1 = parts[1].trim();
                String code = parts[2].trim();

                if (!s3Url.isEmpty()) s3Urls.add(s3Url);
                if (!s3Url1.isEmpty()) s3Urls.add(s3Url1);
                if (!code.isEmpty()) consignmentCodes.add(code);

                lineNumber++;
                if (lineNumber % 100000 == 0) {
                    System.out.println("📥 Lines read: " + lineNumber);
                }
            }
        }

        System.out.println("✅ Total S3 URLs: " + s3Urls.size());
        System.out.println("✅ Unique Consignment Codes: " + consignmentCodes.size());

        // Step 2: Build Aho-Corasick automaton
        Trie trie = Trie.builder()
                .onlyWholeWords()     // Exact match
                .addKeywords(consignmentCodes)
                .build();

        Set<String> matchedCodes = new HashSet<>();

        // Step 3: Scan each S3 URL
        int scanned = 0;
        for (String url : s3Urls) {
            Collection<Emit> emits = trie.parseText(url);
            for (Emit emit : emits) {
                matchedCodes.add(emit.getKeyword());
            }

            scanned++;
            if (scanned % 100000 == 0) {
                System.out.println("🔍 Scanned " + scanned + " URLs...");
            }
        }

        System.out.println("🎯 Final matched consignment codes: " + matchedCodes.size());

        // Step 4: Identify and print unmatched consignment codes (comma-separated)
        Set<String> unmatchedCodes = new HashSet<>(consignmentCodes);
        unmatchedCodes.removeAll(matchedCodes);

        if (!unmatchedCodes.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (String code : unmatchedCodes) {
                sb.append(code).append(",");
            }
            if (sb.length() > 0) sb.setLength(sb.length() - 1); // Remove last comma

            System.out.println("❌ Unmatched Codes (" + unmatchedCodes.size() + "):");
            System.out.println(sb.toString());
        } else {
            System.out.println("✅ All consignment codes matched at least once!");
        }
    }
}
