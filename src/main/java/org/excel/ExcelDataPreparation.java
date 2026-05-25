package org.excel;

import org.apache.poi.ss.usermodel.*;

import java.io.File;
import java.io.FileOutputStream;
import java.util.*;

public class ExcelDataPreparation {

    public static void main(String[] args)
    {
        List<String> files = List.of(
                "/Users/vinaythallapelly/Downloads/SLC_Customer Late Order Report20260215201500.xlsx"
//                "/Users/vinaythallapelly/Downloads/CC Orders Report.xlsx",
//                "/Users/vinaythallapelly/Downloads/SLC Orders Report.xlsx"
        );

        List<String> localOrderCodes = List.of(
                "NC2512111001","NC2512110003","NC2512110002","NC2512110001","HS2512230003","DS2512230003","DS2512230002","DS2512230001","DS2512190001","DC2512030001","DC2512021018","AS2512230003","AS2512230002","AS2512230001","AS2512190001"
        );

        List<String> columnsToRemove = List.of("Account Name","Customer Name", "Customer Email");

        prepareLocalTestData(
                files,
                "Customer Order",   // pass correct column per report if needed
                localOrderCodes,
                columnsToRemove
        );
    }

    public static void prepareLocalTestData(
            List<String> filePaths,
            String orderColumn,
            List<String> replacementOrderCodes,
            List<String> columnsToRemove)
    {
        if (filePaths == null || filePaths.isEmpty())
            throw new IllegalArgumentException("File paths cannot be empty");

        if (replacementOrderCodes == null || replacementOrderCodes.isEmpty())
            throw new IllegalArgumentException("Replacement order codes required");

        int replacementIndex = 0;

        for (String path : filePaths)
        {
            Workbook workbook;

            // ✅ Handle STRICT XLSX files gracefully
            try {
                workbook = WorkbookFactory.create(new File(path));
            }
            catch (org.apache.poi.ooxml.POIXMLException ex)
            {
                throw new RuntimeException(
                        "File '" + path + "' is in STRICT XLSX format.\n" +
                                "👉 Open the file in Excel and Save As → Excel Workbook (*.xlsx)",
                        ex
                );
            }
            catch (Exception ex)
            {
                throw new RuntimeException("Failed opening file " + path, ex);
            }

            try (workbook)
            {
                for (int s = 0; s < workbook.getNumberOfSheets(); s++)
                {
                    Sheet sheet = workbook.getSheetAt(s);
                    Map<String, Integer> columnMap = null;

                    for (int r = 0; r <= sheet.getLastRowNum(); r++)
                    {
                        Row row = sheet.getRow(r);
                        if (row == null)
                            continue;

                        // 🔹 Detect header row
                        if (isHeaderRow(row, List.of(orderColumn)))
                        {
                            columnMap = mapColumns(row);

                            // 🔹 Remove unwanted columns
                            List<Integer> indexesToDelete = new ArrayList<>();

                            for (String colName : columnsToRemove)
                            {
                                Integer idx = columnMap.get(colName);
                                if (idx != null)
                                    indexesToDelete.add(idx);
                            }

                            // sort descending so shifting doesn’t matter
                            indexesToDelete.sort(Comparator.reverseOrder());

                            for (int colIndex : indexesToDelete)
                            {
                                deleteColumn(sheet, colIndex);
                            }
                            continue;
                        }

                        if (columnMap == null)
                            continue;

                        Integer orderColIndex = columnMap.get(orderColumn);
                        if (orderColIndex == null)
                            continue;

                        Cell cell = row.getCell(orderColIndex);
                        if (cell == null)
                            continue;

                        String newCode = replacementOrderCodes.get(
                                replacementIndex % replacementOrderCodes.size());

                        replacementIndex++;

                        cell.setCellValue(newCode);
                    }
                }

                // 🔹 Save new file
                File original = new File(path);
                String newName = original.getName().replace(".xlsx", "_LOCAL.xlsx");

                File output = new File(original.getParent(), newName);

                try (FileOutputStream fos = new FileOutputStream(output))
                {
                    workbook.write(fos);
                }
            }
            catch (Exception ex)
            {
                throw new RuntimeException("Failed processing file " + path, ex);
            }
        }
    }

    private static void deleteColumn(Sheet sheet, int columnIndex)
    {
        for (int r = 0; r <= sheet.getLastRowNum(); r++)
        {
            Row row = sheet.getRow(r);
            if (row == null)
                continue;

            for (int c = columnIndex; c < row.getLastCellNum(); c++)
            {
                Cell oldCell = row.getCell(c + 1);
                Cell newCell = row.getCell(c);

                if (newCell == null)
                    newCell = row.createCell(c);

                if (oldCell != null)
                    copyCell(oldCell, newCell);
                else
                    newCell.setBlank();
            }
        }
    }

    private static void moveColumnToEnd(Sheet sheet, int columnIndex)
    {
        int lastColumn = 0;

        // find max column count
        for (int r = 0; r <= sheet.getLastRowNum(); r++)
        {
            Row row = sheet.getRow(r);
            if (row != null)
                lastColumn = Math.max(lastColumn, row.getLastCellNum());
        }

        for (int r = 0; r <= sheet.getLastRowNum(); r++)
        {
            Row row = sheet.getRow(r);
            if (row == null) continue;

            Cell source = row.getCell(columnIndex);
            Cell target = row.createCell(lastColumn);

            if (source != null)
                copyCell(source, target);
        }
    }

    public static boolean isHeaderRow(Row row, List<String> expectedHeaders) {

        int matchCount = 0;

        for (Cell cell : row) {
            String value = getCellString(cell);

            if (value != null && expectedHeaders.contains(value)) {
                matchCount++;
            }
        }

        // header if 60% of expected headers match
        return matchCount >= Math.max(1, expectedHeaders.size() * 0.6);
    }

    public static String getCellString(Cell cell) {

        if (cell == null) return null;

        switch (cell.getCellType()) {

            case STRING:
                return cell.getStringCellValue().trim();

            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toString();
                }
                return String.valueOf(cell.getNumericCellValue());

            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());

            case FORMULA:
                try {
                    return cell.getStringCellValue();
                } catch (Exception ex) {
                    return String.valueOf(cell.getNumericCellValue());
                }

            case BLANK:
            default:
                return null;
        }
    }

    private static void copyCell(Cell source, Cell target)
    {
        if (source == null || target == null) return;

        target.setCellStyle(source.getCellStyle());

        switch (source.getCellType())
        {
            case STRING:
                target.setCellValue(source.getStringCellValue());
                break;
            case NUMERIC:
                target.setCellValue(source.getNumericCellValue());
                break;
            case BOOLEAN:
                target.setCellValue(source.getBooleanCellValue());
                break;
            case FORMULA:
                target.setCellFormula(source.getCellFormula());
                break;
            case BLANK:
                target.setBlank();
                break;
            default:
                target.setCellValue(getCellString(source));
        }
    }

    public static Map<String, Integer> mapColumns(Row headerRow) {

        Map<String, Integer> map = new LinkedHashMap<>();

        for (Cell cell : headerRow) {
            String header = getCellString(cell);

            if (header != null && !header.isBlank()) {
                map.put(header, cell.getColumnIndex());
            }
        }

        return map;
    }
}
