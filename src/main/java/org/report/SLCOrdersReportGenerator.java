package org.report;

import org.data.ConsignmentRecord;
import org.json.JsonLoader;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SLCOrdersReportGenerator extends BaseReportGenerator {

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
        sheet0.headerData.put("HOMEDELIVERYTRAVELLER", traveller.subList(0,20));
        sheet0.headerData.put("LANDSIDE", landside.subList(0,10));

        // -----------------------
        // SHEET 1 CONFIG
        // -----------------------

        SheetConfig sheet1 = new SheetConfig();
        sheet1.sheetName = "Sheet1";

        sheet1.headerData.put("DEPARTURE", departure.subList(0,10));
        sheet1.headerData.put("HOMEDELIVERYNONTRAVELLER", nonTraveller.subList(0,20));

        // -----------------------
        // SHEET 2 CONFIG
        // -----------------------

        SheetConfig sheet2 = new SheetConfig();
        sheet2.sheetName = "Sheet2";

        sheet2.headerData.put("ARRIVAL", arrival);
        sheet2.headerData.put("DEPARTURE", departure);
        sheet2.headerData.put("LANDSIDE", landside);

        List<SheetConfig> sheets = List.of(sheet0, sheet1, sheet2);

        BaseReportGenerator.generate(
                "ExcelExportData/SLC_ORDERS_TEMPLATE.xlsx",
                sheets,
                "SLC Orders Report"
        );
    }
}
