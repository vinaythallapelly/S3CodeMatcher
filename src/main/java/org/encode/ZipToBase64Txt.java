package org.encode;

import java.io.*;
import java.nio.file.*;
import java.util.Base64;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipToBase64Txt {

    public static void main(String[] args) throws Exception {

        String inputFile = "input/report.xlsx";
        String zipFile = "output/report.zip";
        String base64TxtFile = "output/report_base64.txt";

        zipFile(inputFile, zipFile);

        String base64 = encodeZipToBase64(zipFile);

        Files.write(Paths.get(base64TxtFile), base64.getBytes());

        System.out.println("ZIP created: " + zipFile);
        System.out.println("Base64 TXT created: " + base64TxtFile);
    }

    private static void zipFile(String sourceFile, String zipFile) throws IOException {

        try (
                FileOutputStream fos = new FileOutputStream(zipFile);
                ZipOutputStream zipOut = new ZipOutputStream(fos);
                FileInputStream fis = new FileInputStream(sourceFile)
        ) {

            File fileToZip = new File(sourceFile);

            ZipEntry zipEntry = new ZipEntry(fileToZip.getName());
            zipOut.putNextEntry(zipEntry);

            byte[] bytes = new byte[1024];
            int length;

            while ((length = fis.read(bytes)) >= 0) {
                zipOut.write(bytes, 0, length);
            }

            zipOut.closeEntry();
        }
    }

    private static String encodeZipToBase64(String zipFile) throws IOException {

        byte[] zipBytes = Files.readAllBytes(Paths.get(zipFile));

        return Base64.getEncoder().encodeToString(zipBytes);
    }
}