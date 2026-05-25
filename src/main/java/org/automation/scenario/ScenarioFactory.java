package org.automation.scenario;

import java.util.*;

import static org.automation.scenario.ScenarioConfig.*;

public final class ScenarioFactory {

    private ScenarioFactory() {}

    /* ================= OFFER ================= */

    public static Map<String, Object> buildOffer(
            boolean hasOrigin,
            boolean gstTr,
            boolean gstNt
    ) {
        Map<String, Object> o = new LinkedHashMap<>();

        o.put("id", OFFER_ID);
        o.put("productCode", PRODUCT_CODE);
        o.put("price", OFFER_PRICE);

        if (hasOrigin) o.put("originPrice", ORIGIN_PRICE);

        o.put("gstAbsorbedTraveller", gstTr);
        o.put("gstAbsorbedNonTraveller", gstNt);

        o.put("dutyApplicable", DUTY_APPLICABLE);
        o.put("dutyAbsorbedTraveller", DUTY_ABS_TR);
        o.put("dutyAbsorbedNonTraveller", DUTY_ABS_NT);

        return o;
    }

    /* ================= CHANNEL PRICING ================= */

    public static List<Map<String, Object>> buildChannels(
            boolean hasDiscount,
            int stock,
            boolean staff
    ) {
        if (!hasDiscount) return Collections.emptyList();

        List<Map<String, Object>> list = new ArrayList<>();

        for (String logical : LOGICAL_CHANNELS) {
            for (String channelCode : resolveChannels(logical, staff)) {

                Map<String, Object> ch = new LinkedHashMap<>();
                ch.put("channelCode", channelCode);
                ch.put("price", OFFER_PRICE);
                ch.put("originPrice", ORIGIN_PRICE);
                ch.put("discountPrice", DISCOUNT_PRICE);

                if (stock >= 0) {
                    ch.put("committedStock", stock);
                    ch.put("unitSold", UNIT_SOLD);
                    ch.put("availableCommittedStock", stock);
                    ch.put("priceID", channelCode + "_PRICE");
                }

                list.add(ch);
            }
        }
        return list;
    }

    private static List<String> resolveChannels(String logical, boolean staff) {

        String s = staff ? "_STAFF" : "";

        switch (logical) {
            case "ARRIVAL":
                return List.of("ARRIVAL" + s, "HOMEDELIVERYTRAVELLER" + s);
            case "DEPARTURE":
                return List.of("DEPARTURE" + s);
            case "NONTRAVELLER":
                return List.of("HOMEDELIVERYNONTRAVELLER" + s, "LANDSIDE" + s);
            default:
                return List.of();
        }
    }

    /* ================= DISCOUNT ROWS ================= */

    public static List<Map<String, Object>> buildDiscounts(
            boolean customer,
            boolean staff,
            int staffStock
    ) {
        List<Map<String, Object>> list = new ArrayList<>();

        if (customer) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("currencyIso", "SGD");
            d.put("discountType", "FIXED");
            d.put("discountValue", CUSTOMER_DISCOUNT_VALUE);
            d.put("staff", false);
            d.put("priceOverride", true);
            d.put("startTime", START_DATE);
            d.put("endTime", END_DATE);
            list.add(d);
        }

        if (staff) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("currencyIso", "SGD");
            d.put("discountType", "FIXED");
            d.put("discountValue", STAFF_DISCOUNT_VALUE);
            d.put("staff", true);
            d.put("priceOverride", true);
            d.put("startTime", START_DATE);
            d.put("endTime", END_DATE);

            if (staffStock >= 0) {
                d.put("committedStock", staffStock);
                d.put("unitSold", UNIT_SOLD);
                d.put("availableCommittedStock", staffStock);
                d.put("priceID", "STAFF_DISC_PRICE");
            }
            list.add(d);
        }

        return list;
    }
}
