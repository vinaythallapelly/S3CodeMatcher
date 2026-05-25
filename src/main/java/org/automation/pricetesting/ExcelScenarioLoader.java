package org.automation.pricetesting;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.math.BigDecimal;
import java.util.*;

public class ExcelScenarioLoader {

    private static final String INPUT =
            "src/main/resources/pricing-scenarios.xlsx";

    private static final String OUTPUT =
            "src/main/resources/price-scenarios-auto.json";

    public static void main(String[] args) throws Exception {
        List<Map<String, Object>> scenarios = readExcel();
        writeJson(scenarios);
        System.out.println("✅ Generated JSON scenarios: " + scenarios.size());
    }

    private static List<Map<String, Object>> readExcel() throws Exception {
        List<Map<String, Object>> scenarios = new ArrayList<>();

        try (Workbook wb = new XSSFWorkbook(new FileInputStream(INPUT))) {
            Sheet sheet = wb.getSheetAt(0);

            Map<String, Integer> colIndex = headerMap(sheet.getRow(0));

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                Map<String, Object> scenario = new LinkedHashMap<>();

                scenario.put("scenarioId", get(row, colIndex, "scenarioId"));
                scenario.put("scenarioExplanation",
                        get(row, colIndex, "scenario_explanation"));

                scenario.put("offer", buildOffer(row, colIndex));
                scenario.put("channels", buildChannels(row, colIndex));
                scenario.put("discounts", buildDiscounts(row, colIndex));
                scenario.put("upcomingPrices", buildUpcoming(row, colIndex));

                scenarios.add(scenario);
            }
        }
        return scenarios;
    }

    // ---------- OFFER ----------
    private static Map<String, Object> buildOffer(Row row, Map<String, Integer> c) {
        Map<String, Object> o = new LinkedHashMap<>();

        put(o, "id", get(row, c, "offerId"));
        put(o, "productCode", get(row, c, "productCode"));
        put(o, "price", num(row, c, "price"));
        put(o, "originPrice", num(row, c, "originPrice"));

        put(o, "gstAbsorbedTraveller", bool(row, c, "gstAbsorbedTraveller"));
        put(o, "gstAbsorbedNonTraveller", bool(row, c, "gstAbsorbedNonTraveller"));
        put(o, "dutyApplicable", bool(row, c, "dutyApplicable"));
        put(o, "dutyAmount", num(row, c, "dutyAmount"));
        put(o, "dutyAbsorbedTraveller", bool(row, c, "dutyAbsorbedTraveller"));
        put(o, "dutyAbsorbedNonTraveller", bool(row, c, "dutyAbsorbedNonTraveller"));

        return o;
    }

    // ---------- CHANNELS ----------
    private static List<Map<String, Object>> buildChannels(Row row, Map<String, Integer> c) {
        List<Map<String, Object>> list = new ArrayList<>();
        addChannel(list, row, c, "ARR", "ARRIVAL");
        addChannel(list, row, c, "ARR_STAFF", "ARRIVAL_STAFF");
        addChannel(list, row, c, "DEP", "DEPARTURE");
        addChannel(list, row, c, "DEP_STAFF", "DEPARTURE_STAFF");
        addChannel(list, row, c, "NT", "NONTRAVELLER");
        addChannel(list, row, c, "NT_STAFF", "NONTRAVELLER_STAFF");
        return list;
    }

    private static void addChannel(List<Map<String, Object>> list,
                                   Row row, Map<String, Integer> c,
                                   String prefix, String code) {

        BigDecimal price = num(row, c, prefix + "_price");
        if (price == null) return;

        Map<String, Object> ch = new LinkedHashMap<>();
        ch.put("channelCode", code);
        ch.put("price", price);
        put(ch, "originPrice", num(row, c, prefix + "_originPrice"));
        put(ch, "discountPrice", num(row, c, prefix + "_discountPrice"));
        put(ch, "committedStock", intVal(row, c, prefix + "_committedStock"));
        put(ch, "unitSold", intVal(row, c, prefix + "_unitSold"));
        put(ch, "availableCommittedStock", intVal(row, c, prefix + "_availableStock"));
        put(ch, "priceID", get(row, c, prefix + "_priceId"));

        list.add(ch);
    }

    // ---------- DISCOUNTS ----------
    private static List<Map<String, Object>> buildDiscounts(Row row, Map<String, Integer> c) {
        List<Map<String, Object>> list = new ArrayList<>();

        if (num(row, c, "discountRow_customerDiscountValue") != null) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("staff", false);
            d.put("currencyIso", "SGD");
            d.put("discountType", get(row, c, "discountRow_customerDiscountType"));
            d.put("discountValue", num(row, c, "discountRow_customerDiscountValue"));
            d.put("startTime", get(row, c, "discountRow_customerStartDate"));
            d.put("endTime", get(row, c, "discountRow_customerEndDate"));
            d.put("priceOverride", true);
            list.add(d);
        }

        if (num(row, c, "discountRow_staffDiscountValue") != null) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("staff", true);
            d.put("currencyIso", "SGD");
            d.put("discountType", get(row, c, "discountRow_staffDiscountType"));
            d.put("discountValue", num(row, c, "discountRow_staffDiscountValue"));
            d.put("startTime", get(row, c, "discountRow_staffStartDate"));
            d.put("endTime", get(row, c, "discountRow_staffEndDate"));
            d.put("priceOverride", true);
            list.add(d);
        }

        return list;
    }

    // ---------- UPCOMING ----------
    private static List<Map<String, Object>> buildUpcoming(Row row, Map<String, Integer> c) {
        List<Map<String, Object>> list = new ArrayList<>();
        addUpcoming(list, row, c, "UP_ARR", "ARRIVAL");
        addUpcoming(list, row, c, "UP_ARR_STAFF", "ARRIVAL_STAFF");
        addUpcoming(list, row, c, "UP_DEP", "DEPARTURE");
        addUpcoming(list, row, c, "UP_DEP_STAFF", "DEPARTURE_STAFF");
        addUpcoming(list, row, c, "UP_NT", "NONTRAVELLER");
        addUpcoming(list, row, c, "UP_NT_STAFF", "NONTRAVELLER_STAFF");
        return list;
    }

    private static void addUpcoming(List<Map<String, Object>> list,
                                    Row row, Map<String, Integer> c,
                                    String prefix, String code) {

        BigDecimal price = num(row, c, prefix + "_price");
        if (price == null) return;

        Map<String, Object> up = new LinkedHashMap<>();
        up.put("channelCode", code);
        up.put("price", price);
        put(up, "originPrice", num(row, c, prefix + "_originPrice"));
        put(up, "discountPrice", num(row, c, prefix + "_discountPrice"));
        put(up, "committedStock", intVal(row, c, prefix + "_committedStock"));
        put(up, "unitSold", intVal(row, c, prefix + "_unitSold"));
        put(up, "availableCommittedStock", intVal(row, c, prefix + "_availableStock"));
        put(up, "priceID", get(row, c, prefix + "_priceId"));

        list.add(up);
    }

    // ---------- HELPERS ----------
    private static Map<String, Integer> headerMap(Row header) {
        Map<String, Integer> map = new HashMap<>();
        for (Cell c : header) map.put(c.getStringCellValue(), c.getColumnIndex());
        return map;
    }

    private static String get(Row row, Map<String, Integer> col, String key) {
        Integer idx = col.get(key);
        if (idx == null) return null;

        Cell cell = row.getCell(idx, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();

            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toString();
                }
                double d = cell.getNumericCellValue();
                // remove .0 for whole numbers
                if (d == Math.floor(d)) {
                    return String.valueOf((long) d);
                }
                return String.valueOf(d);

            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());

            case FORMULA:
                return cell.getCellFormula();

            case BLANK:
            default:
                return null;
        }
    }

    private static BigDecimal num(Row r, Map<String, Integer> c, String k) {
        String v = get(r, c, k);
        return v == null || v.isEmpty() ? null : new BigDecimal(v);
    }

    private static Integer intVal(Row r, Map<String, Integer> c, String k) {
        String v = get(r, c, k);
        return v == null || v.isEmpty() ? null : Integer.parseInt(v);
    }

    private static Boolean bool(Row r, Map<String, Integer> c, String k) {
        String v = get(r, c, k);
        return v == null || v.isEmpty() ? null : Boolean.parseBoolean(v);
    }

    private static void put(Map<String, Object> m, String k, Object v) {
        if (v != null) m.put(k, v);
    }

    private static void writeJson(List<Map<String, Object>> scenarios) throws Exception {
        ObjectMapper om = new ObjectMapper();
        om.enable(SerializationFeature.INDENT_OUTPUT);
        Map<String, Object> root = Map.of("scenarios", scenarios);
        om.writeValue(new File(OUTPUT), root);
    }
}
