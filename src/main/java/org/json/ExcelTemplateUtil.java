package org.json;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;

public class ExcelTemplateUtil {

    public static Row copyRow(Sheet sheet, Row sourceRow, int rowIndex) {

        Row newRow = sheet.createRow(rowIndex);

        for(int i=0;i<sourceRow.getLastCellNum();i++) {

            Cell oldCell = sourceRow.getCell(i);
            if(oldCell==null) continue;

            Cell newCell = newRow.createCell(i);
            newCell.setCellStyle(oldCell.getCellStyle());

            switch (oldCell.getCellType()) {

                case STRING ->
                        newCell.setCellValue(oldCell.getStringCellValue());

                case NUMERIC ->
                        newCell.setCellValue(oldCell.getNumericCellValue());

                default ->
                        newCell.setCellValue(oldCell.toString());
            }
        }

        return newRow;
    }

    public static void copyMerged(Sheet sheet,
                                  Sheet template,
                                  int sourceRow,
                                  int targetRow)
    {

        for (int i = 0; i < template.getNumMergedRegions(); i++)
        {
            CellRangeAddress region = template.getMergedRegion(i);

            if(region.getFirstRow() == sourceRow &&
                    region.getLastRow() == sourceRow)
            {

                CellRangeAddress newRegion =
                        new CellRangeAddress(
                                targetRow,
                                targetRow,
                                region.getFirstColumn(),
                                region.getLastColumn()
                        );

                boolean exists = false;

                for(int j=0;j<sheet.getNumMergedRegions();j++)
                {
                    CellRangeAddress existing = sheet.getMergedRegion(j);

                    if(existing.getFirstRow()==newRegion.getFirstRow() &&
                            existing.getLastRow()==newRegion.getLastRow() &&
                            existing.getFirstColumn()==newRegion.getFirstColumn() &&
                            existing.getLastColumn()==newRegion.getLastColumn())
                    {
                        exists = true;
                        break;
                    }
                }

                if(!exists)
                {
                    sheet.addMergedRegion(newRegion);
                }
            }
        }
    }
}