package org.report;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.data.ConsignmentRecord;
import org.json.ExcelTemplateUtil;
import org.json.JsonLoader;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class SLCLateOrdersReportGenerator extends BaseReportGenerator {

    public static void main(String[] args) throws Exception {

        List<ConsignmentRecord> arrival =
                JsonLoader.load("ExcelExportData/Consignment-Arrival.json");

        List<ConsignmentRecord> departure =
                JsonLoader.load("ExcelExportData/Consignment-Departure.json");

        List<ConsignmentRecord> traveller =
                JsonLoader.load("ExcelExportData/Consignment-HomeTraveller.json");

        List<ConsignmentRecord> landside =
                JsonLoader.load("ExcelExportData/Consignment-Landside.json");

        List<ConsignmentRecord> nonTraveller =
                JsonLoader.load("ExcelExportData/Consignment-HomeNonTraveller.json");

        // -----------------------
        // SHEET 0 CONFIG
        // -----------------------

        SheetConfig sheet0 = new SheetConfig();
        sheet0.sheetName = "Sheet0";

        sheet0.headerData.put("ARRIVAL", arrival.subList(0,10));
        sheet0.headerData.put("HOMEDELIVERYTRAVELLER", traveller.subList(0,5));
        sheet0.headerData.put("LANDSIDE", landside.subList(0,4));

        // -----------------------
        // SHEET 1 CONFIG
        // -----------------------

        SheetConfig sheet1 = new SheetConfig();
        sheet1.sheetName = "Sheet1";

        sheet1.headerData.put("DEPARTURE", departure.subList(0,3));
        sheet1.headerData.put("HOMEDELIVERYNONTRAVELLER", nonTraveller.subList(0,10));

        List<SheetConfig> sheets = List.of(sheet0, sheet1);

        generate(
                "ExcelExportData/SLC_CUSTOMER_LATE_ORDER_REPORT_TEMPLATE.xlsx",
                sheets,
                "SLC_Customer Late Order Report"
        );
    }

    public static void generate(String templateFile,
                                List<SheetConfig> sheets,
                                String reportName) throws Exception {

        InputStream template =
                Thread.currentThread()
                        .getContextClassLoader()
                        .getResourceAsStream(templateFile);

        XSSFWorkbook workbook = new XSSFWorkbook(template);

        Sheet templateSheet = workbook.getSheetAt(0);

        int orderTypeRowIndex = 11;
        int headerRowIndex = 12;
        int dataStartRow = 13;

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

            Row templateOrderType = sheet.getRow(orderTypeRowIndex);
            Row templateHeader = sheet.getRow(headerRowIndex);

            int rowIndex = dataStartRow;

            // ---- Only ONE header per sheet ----
            Map.Entry<String, List<ConsignmentRecord>> entry =
                    config.headerData.entrySet().iterator().next();

            String header = entry.getKey();
            List<ConsignmentRecord> records = entry.getValue();

            // Order Type Row
            Row orderRow =
                    ExcelTemplateUtil.copyRow(sheet, templateOrderType, rowIndex);

            ExcelTemplateUtil.copyMerged(sheet, sheet,
                    orderTypeRowIndex, rowIndex);

            for(Cell cell : orderRow)
            {
                if(cell.getCellType() == CellType.STRING)
                {
                    String val = cell.getStringCellValue();

                    if(val.contains("SG DELIVERY") || val.contains("Order Type"))
                    {
                        cell.setCellValue("Order Type: " + header);
                    }
                }
            }

            rowIndex++;

            // Header Row
            Row headerRow =
                    ExcelTemplateUtil.copyRow(sheet, templateHeader, rowIndex);

            ExcelTemplateUtil.copyMerged(sheet, sheet,
                    headerRowIndex, rowIndex);

            rowIndex++;

            // Data Rows
            for(ConsignmentRecord c : records)
            {
                Row row = sheet.createRow(rowIndex++);

                row.createCell(0).setCellValue(c.code);
                row.createCell(1).setCellValue(c.OrderStatus);
                row.createCell(2).setCellValue(c.Merchant);
                row.createCell(3).setCellValue(c.ASNStatus);
                row.createCell(4).setCellValue(c.ASNCloseDate);
                row.createCell(5).setCellValue(c.DeliveryMode);
                row.createCell(6).setCellValue(c.DeliveryDate);
            }
        }

        String timestamp =
                new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());

        String output =
                "output/" + reportName + "_" + timestamp + ".xlsx";

        FileOutputStream fos = new FileOutputStream(output);

        workbook.write(fos);
        workbook.close();

        System.out.println("Generated -> " + output);
    }
}
