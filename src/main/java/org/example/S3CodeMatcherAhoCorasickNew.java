package org.example;

import org.ahocorasick.trie.Emit;
import org.ahocorasick.trie.Trie;

import java.io.BufferedReader;
import java.io.FileReader;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

public class S3CodeMatcherAhoCorasickNew {

    private static final String RECEIPT_PATH = "/Users/vinaythallapelly/Downloads/S3data/S3receipts.csv";
    private static final String DO_PATH = "/Users/vinaythallapelly/Downloads/S3data/S3doSlips.csv";
    private static final String ACK_PATH = "/Users/vinaythallapelly/Downloads/S3data/S3ackSlips.csv";
    private static final String CANCEL_PATH = "/Users/vinaythallapelly/Downloads/S3data/S3cancelSlips.csv";
    private static final String RETURN_PATH = "/Users/vinaythallapelly/Downloads/S3data/S3returnSlips.csv";
    private static final String PROD_CONSIGNMENT_CODES = "/Users/vinaythallapelly/Downloads/EnvData/PRODConsignmentCodes.csv";
    private static final String PROD_RETURN_CANCEL_SLIPS = "/Users/vinaythallapelly/Downloads/EnvData/PRODReturnCancelUrls.csv";
    private static final String UAT_CONSIGNMENT_CODES = "/Users/vinaythallapelly/Downloads/EnvData/UATConsignmentCodes.csv";
    private static final String UAT_RETURN_CANCEL_SLIPS = "/Users/vinaythallapelly/Downloads/EnvData/UATReturnCancelUrls.csv";
    private static final String DEV_CONSIGNMENT_CODES = "/Users/vinaythallapelly/Downloads/EnvData/DEVConsignmentCodes.csv";
    private static final String DEV_RETURN_CANCEL_SLIPS = "/Users/vinaythallapelly/Downloads/EnvData/DEVReturnCancelUrls.csv";

    public static void main(String[] args) {
        try {
            processReceipts();
            processGeneric(DO_PATH, "Delivery Order");
            processGeneric(ACK_PATH, "Acknowledgement");
            processGeneric(RETURN_PATH, "Return Cancel");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void processGeneric(String filePath, String label) throws Exception {
        Instant start = Instant.now();
        log("Starting " + label + " processing");

        List<String> s3Urls = new ArrayList<>();
        Set<String> expectedItems = new HashSet<>();

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length < 2) continue;

                String s3Url = parts[0].trim();
                String code = parts[1].trim();

                if (!s3Url.isEmpty()) s3Urls.add(s3Url);
                if (!code.isEmpty()) expectedItems.add(code);
            }
        }

        log("Total S3 URLs (" + label + "): " + s3Urls.size());
        log("Unique Consignment Codes: " + expectedItems.size());

        Trie trie = Trie.builder()
                .onlyWholeWords()
                .addKeywords(expectedItems)
                .build();

        Set<String> matched = new HashSet<>();
        for (String url : s3Urls) {
            Collection<Emit> emits = trie.parseText(url);
            for (Emit emit : emits) {
                matched.add(emit.getKeyword());
            }
        }

        Set<String> unmatched = new HashSet<>(expectedItems);
        unmatched.removeAll(matched);

        double matchPercent = ((double) matched.size() / expectedItems.size()) * 100;
        log("Matched: " + matched.size() + " (" + String.format("%.2f", matchPercent) + "%)");
        log("Unmatched: " + unmatched.size());

        Instant end = Instant.now();
        log("Completed " + label + " in " + Duration.between(start, end).getSeconds() + "s\n");
    }

    public static void processReceipts() throws Exception {
        Instant start = Instant.now();
        log("Starting Receipt processing");

        List<String> s3Urls = new ArrayList<>();
        Set<String> consignmentCodes = new HashSet<>();

        try (BufferedReader br = new BufferedReader(new FileReader(RECEIPT_PATH))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length < 3) continue;

                String s3Url1 = parts[0].trim();
                String s3Url2 = parts[1].trim();
                String code = parts[2].trim();

                if (!s3Url1.isEmpty()) s3Urls.add(s3Url1);
                if (!s3Url2.isEmpty()) s3Urls.add(s3Url2);
                if (!code.isEmpty()) consignmentCodes.add(code);
            }
        }

        log("Total Receipt URLs: " + s3Urls.size());
        log("Unique Consignment Codes: " + consignmentCodes.size());

        Trie trie = Trie.builder()
                .onlyWholeWords()
                .addKeywords(consignmentCodes)
                .build();

        Set<String> matched = new HashSet<>();
        for (String url : s3Urls) {
            Collection<Emit> emits = trie.parseText(url);
            for (Emit emit : emits) {
                matched.add(emit.getKeyword());
            }
        }

        Set<String> unmatched = new HashSet<>(consignmentCodes);
        unmatched.removeAll(matched);

        double matchPercent = ((double) matched.size() / consignmentCodes.size()) * 100;
        log("Matched: " + matched.size() + " (" + String.format("%.2f", matchPercent) + "%)");
        log("Unmatched: " + unmatched.size());

        Instant end = Instant.now();
        log("Completed Receipt processing in " + Duration.between(start, end).getSeconds() + "s\n");
    }

    private static void log(String msg) {
        System.out.println(msg);
    }
}
