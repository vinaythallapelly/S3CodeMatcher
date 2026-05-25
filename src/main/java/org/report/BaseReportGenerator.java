package org.report;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import org.data.ConsignmentRecord;
import org.json.ExcelTemplateUtil;
import org.json.PlaceholderUtil;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;

public class BaseReportGenerator {

    public static void generate(String templateFile,
                                List<SheetConfig> sheets,
                                String reportName) throws Exception {

        InputStream template =
                Thread.currentThread()
                        .getContextClassLoader()
                        .getResourceAsStream(templateFile);

        XSSFWorkbook workbook = new XSSFWorkbook(template);

        Sheet templateSheet = workbook.getSheetAt(0);

        int headerRowIndex = 5;
        int orderTypeRowIndex = 4;

        int start = orderTypeRowIndex;
        int end = templateSheet.getLastRowNum();

        for(int i=0;i<sheets.size();i++)
        {
            SheetConfig config = sheets.get(i);

            Sheet sheet;

            if(i==0)
            {
                sheet = templateSheet;
            }
            else
            {
                sheet = workbook.cloneSheet(0);
            }

            workbook.setSheetName(i, config.sheetName);

            Row templateHeader = sheet.getRow(headerRowIndex);
            Row templateOrderType = sheet.getRow(orderTypeRowIndex);

            int rowIndex = headerRowIndex + 1;

            for(String header : config.headerData.keySet())
            {
                Row orderRow =
                        ExcelTemplateUtil.copyRow(sheet,templateOrderType,rowIndex);

                ExcelTemplateUtil.copyMerged(sheet,sheet,
                        orderTypeRowIndex,rowIndex);

                for(Cell cell : orderRow)
                {
                    if(cell.getCellType()==CellType.STRING)
                    {
                        String val = cell.getStringCellValue();

                        if(val.contains("{{CHECKOUTTYPE}}"))
                        {
                            cell.setCellValue(val.replace("{{CHECKOUTTYPE}}", header));
                        }
                    }
                }

                rowIndex++;

                Row headerRow =
                        ExcelTemplateUtil.copyRow(sheet,templateHeader,rowIndex);

                ExcelTemplateUtil.copyMerged(sheet,sheet,
                        headerRowIndex,rowIndex);

                rowIndex++;

                for(ConsignmentRecord c : config.headerData.get(header))
                {
                    Row row = sheet.createRow(rowIndex++);

                    row.createCell(0).setCellValue(c.Merchant);
                    row.createCell(1).setCellValue(c.code);
                    row.createCell(2).setCellValue(c.OrderDateTime);
                    row.createCell(3).setCellValue(c.DeliveryDate);
                    row.createCell(4).setCellValue(c.DeliveryTime);
                    row.createCell(5).setCellValue(c.ShippedDate);
                    row.createCell(6).setCellValue(c.Carrier);
                    row.createCell(7).setCellValue(c.DeliveryMode);
                    row.createCell(8).setCellValue(c.TotalMerchant);
                    row.createCell(9).setCellValue(c.TotalOrderline);
                    row.createCell(10).setCellValue(c.TotalQty);
                }
            }
        }

        String timestamp =
                new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());

        String output =
                "output/"+reportName+"_"+timestamp+".xlsx";

        FileOutputStream fos = new FileOutputStream(output);

        workbook.write(fos);
        workbook.close();
    }
}