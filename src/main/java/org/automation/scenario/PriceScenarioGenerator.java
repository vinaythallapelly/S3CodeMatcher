package org.automation.scenario;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.*;

public class PriceScenarioGenerator {

    private static final String OUTPUT_DIR = "src/main/resources/scenarios";
    private static final String FILE_PREFIX = "price-scenario-";

    private static final String OFFER_ID = "21060397";
    private static final String PRODUCT_CODE = "mp187566002";

    private static final SimpleDateFormat DATE_FMT =
            new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");

    private static final BigDecimal BASE_PRICE = BigDecimal.valueOf(135);
    private static final BigDecimal ORIGIN_PRICE = BigDecimal.valueOf(150);

    public static void main(String[] args) throws Exception {

        ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

        File outDir = new File(OUTPUT_DIR);
        if (!outDir.exists()) outDir.mkdirs();

        List<OfferVariant> offerVariants = buildOfferVariants();
        List<ChannelVariant> channelVariants = buildChannelVariants();
        List<DiscountVariant> discountVariants = buildDiscountVariants();
        List<UpcomingVariant> upcomingVariants = buildUpcomingVariants();

        int fileIndex = 1;

        for (OfferVariant ov : offerVariants) {
            for (ChannelVariant cv : channelVariants) {
                for (DiscountVariant dv : discountVariants) {
                    for (UpcomingVariant uv : upcomingVariants) {

                        OfferScenarioFile file = new OfferScenarioFile();
                        List<OfferScenario> scenarios = new ArrayList<>();

                        scenarios.add(buildScenario(ov, cv, dv, uv, false, false));
                        scenarios.add(buildScenario(ov, cv, dv, uv, true, true));

                        setField(file, "scenarios", scenarios);

                        String fileName = FILE_PREFIX +
                                String.format("%04d", fileIndex++) + ".json";

                        mapper.writeValue(new File(outDir, fileName), file);
                    }
                }
            }
        }
    }

    private static OfferScenario buildScenario(
            OfferVariant ov,
            ChannelVariant cv,
            DiscountVariant dv,
            UpcomingVariant uv,
            boolean gstTr,
            boolean gstNt) {

        OfferScenario s = new OfferScenario();

        String scenarioId =
                ov.name + "_" +
                        cv.name + "_" +
                        dv.name + "_" +
                        uv.name + "_" +
                        "GST_TR_" + (gstTr ? "ABS" : "ADD") +
                        "_NT_" + (gstNt ? "ABS" : "ADD");

        setField(s, "scenarioId", scenarioId);

        Offer offer = ov.build(gstTr, gstNt);
        setField(s, "offer", offer);
        setField(s, "channels", cv.build(offer.getId()));
        setField(s, "discounts", dv.build(offer.getId()));
        setField(s, "upcomingPrices", uv.build(offer.getId()));

        return s;
    }

    // ================= OFFER VARIANTS =================

    private static List<OfferVariant> buildOfferVariants() {
        List<OfferVariant> list = new ArrayList<>();

        list.add(new OfferVariant("O_PRICE_ONLY", (t, n) -> {
            Offer o = baseOffer(t, n);
            o.setPrice(BASE_PRICE);
            o.setOriginPrice(BASE_PRICE);
            return o;
        }));

        list.add(new OfferVariant("O_PRICE_ORIGIN", (t, n) -> {
            Offer o = baseOffer(t, n);
            o.setPrice(BASE_PRICE);
            o.setOriginPrice(ORIGIN_PRICE);
            return o;
        }));

        list.add(new OfferVariant("O_PRICE_DISC_ORIGIN", (t, n) -> {
            Offer o = baseOffer(t, n);
            o.setPrice(BigDecimal.valueOf(110.05));
            o.setDiscountPrice(BigDecimal.valueOf(110.05));
            o.setOriginPrice(BASE_PRICE);
            return o;
        }));

        list.add(new OfferVariant("O_PRICE_DISC_STOCK_STAFF_ORIGIN", (t, n) -> {
            Offer o = baseOffer(t, n);
            o.setPrice(BigDecimal.valueOf(105));
            o.setDiscountPrice(BigDecimal.valueOf(105));
            o.setDiscountCommittedStock(5);
            o.setStaffPrice(BigDecimal.valueOf(109));
            o.setStaffDiscountCommittedStock(10);
            o.setOriginPrice(BASE_PRICE);
            return o;
        }));

        return list;
    }

    private static Offer baseOffer(boolean gstTr, boolean gstNt) {
        Offer o = new Offer();
        o.setId(OFFER_ID);
        o.setProductCode(PRODUCT_CODE);
        o.setGstAbsorbedTraveller(gstTr);
        o.setGstAbsorbedNonTraveller(gstNt);
        o.setDutyApplicable(true);
        o.setDutyAbsorbedTraveller(true);
        o.setDutyAbsorbedNonTraveller(true);
        o.setActive(true);
        return o;
    }

    // ================= CHANNEL VARIANTS =================

    private static List<ChannelVariant> buildChannelVariants() {
        return List.of(
                new ChannelVariant("C_NONE", id -> List.of()),

                new ChannelVariant("C_ARRIVAL", id ->
                        List.of(channel("ARRIVAL", id, 140))),

                new ChannelVariant("C_ARR_DEP", id ->
                        List.of(
                                channel("ARRIVAL", id, 140),
                                channel("DEPARTURE", id, 130)
                        )),

                new ChannelVariant("C_MIXED", id ->
                        List.of(
                                channel("ARRIVAL", id, 140),
                                channel("ARRIVAL_STAFF", id, 120)
                        ))
        );
    }

    private static ChannelPricing channel(String code, String offerId, double price) {
        ChannelPricing c = new ChannelPricing();
        c.setChannelCode(code);
        c.setOfferId(offerId);
        c.setPrice(BigDecimal.valueOf(price));
        c.setOriginPrice(BigDecimal.valueOf(price + 10));
        c.setPriceID(UUID.randomUUID().toString());
        c.setCommittedStock(10);
        c.setAvailableCommittedStock(5);
        c.setUnitSold(5);
        return c;
    }

    // ================= UPCOMING VARIANTS =================

    private static List<UpcomingVariant> buildUpcomingVariants() {
        return List.of(
                new UpcomingVariant("U_NONE", id -> List.of()),

                new UpcomingVariant("U_ALL", id ->
                        List.of(upcoming("ALL", id))),

                new UpcomingVariant("U_MIXED", id ->
                        List.of(
                                upcoming("ARRIVAL", id),
                                upcoming("ALL_STAFF", id)
                        ))
        );
    }

    private static UpcomingPriceRow upcoming(String code, String offerId) {
        UpcomingPriceRow u = new UpcomingPriceRow();
        u.setOfferId(offerId);
        u.setChannelCode(code);
        u.setPrice(BigDecimal.valueOf(120));
        u.setOriginPrice(BigDecimal.valueOf(135));
        u.setDiscountPrice(BigDecimal.valueOf(120));

        Calendar c = Calendar.getInstance();
        u.setStartDate(DATE_FMT.format(c.getTime()));
        c.add(Calendar.DAY_OF_MONTH, 30);
        u.setEndDate(DATE_FMT.format(c.getTime()));

        u.setCommittedStock(10);
        u.setAvailableCommittedStock(5);
        u.setUnitSold(5);
        return u;
    }

    // ================= DISCOUNT VARIANTS =================

    private static List<DiscountVariant> buildDiscountVariants() {
        return List.of(
                new DiscountVariant("D_NONE", id -> List.of()),

                new DiscountVariant("D_CUST_FIXED", id ->
                        List.of(discount(id, false, "FIXED", 35))),

                new DiscountVariant("D_STAFF_FIXED", id ->
                        List.of(discount(id, true, "FIXED", 45)))
        );
    }

    private static OfferDiscountRow discount(
            String offerId,
            boolean staff,
            String type,
            double value) {

        OfferDiscountRow d = new OfferDiscountRow();
        setField(d, "offerId", offerId);
        setField(d, "currencyIso", "SGD");
        setField(d, "discountType", type);
        setField(d, "staff", staff);
        setField(d, "discountValue", value);
        setField(d, "priceOverride", true);

        Calendar c = Calendar.getInstance();
        setField(d, "startTime", DATE_FMT.format(c.getTime()));
        c.add(Calendar.DAY_OF_MONTH, 10);
        setField(d, "endTime", DATE_FMT.format(c.getTime()));
        return d;
    }

    // ================= UTIL =================

    private static void setField(Object o, String name, Object value) {
        try {
            var f = o.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(o, value);
        } catch (Exception ignored) {}
    }

    // ================= VARIANT TYPES =================

    private interface OfferBuilder {
        Offer build(boolean gstTr, boolean gstNt);
    }

    private record OfferVariant(String name, OfferBuilder builder) {
        Offer build(boolean gstTr, boolean gstNt) {
            return builder.build(gstTr, gstNt);
        }
    }

    private record ChannelVariant(
            String name,
            java.util.function.Function<String, List<ChannelPricing>> builder) {
        List<ChannelPricing> build(String offerId) {
            return builder.apply(offerId);
        }
    }

    private record UpcomingVariant(
            String name,
            java.util.function.Function<String, List<UpcomingPriceRow>> builder) {
        List<UpcomingPriceRow> build(String offerId) {
            return builder.apply(offerId);
        }
    }

    private record DiscountVariant(
            String name,
            java.util.function.Function<String, List<OfferDiscountRow>> builder) {
        List<OfferDiscountRow> build(String offerId) {
            return builder.apply(offerId);
        }
    }
}
