package org.json;

import org.apache.poi.ss.usermodel.*;

public class PlaceholderUtil {

    public static void replaceRow(Row row, String placeholder, String value) {

        for(Cell cell : row) {

            if(cell.getCellType()==CellType.STRING) {

                String text = cell.getStringCellValue();

                if(text.contains(placeholder)) {

                    cell.setCellValue(text.replace(placeholder,value));
                }
            }
        }
    }
}