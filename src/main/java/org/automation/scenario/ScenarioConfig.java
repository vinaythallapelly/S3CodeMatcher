package org.automation.scenario;

import java.math.BigDecimal;
import java.util.List;

public final class ScenarioConfig {

    private ScenarioConfig() {}

    /* ================= IDENTIFIERS ================= */
    public static final String OFFER_ID     = "21060397";
    public static final String PRODUCT_CODE = "mp187566002";

    /* ================= BASE PRICES ================= */
    public static final BigDecimal OFFER_PRICE  = new BigDecimal("135");
    public static final BigDecimal ORIGIN_PRICE = new BigDecimal("150");

    public static final BigDecimal DISCOUNT_PRICE = new BigDecimal("120");
    public static final BigDecimal STAFF_PRICE    = new BigDecimal("110");

    /* ================= DISCOUNT VALUES ================= */
    public static final int CUSTOMER_DISCOUNT_VALUE = 35;
    public static final int STAFF_DISCOUNT_VALUE    = 45;

    /* ================= DATE FORMAT (IMPEX SAFE) ================= */
    public static final String DATE_FORMAT = "dd.MM.yyyy hh:mm:ss";
    public static final String START_DATE  = "01.02.2026 00:00:00";
    public static final String END_DATE    = "01.10.2026 00:00:00";

    /* ================= STOCK RULES ================= */
    // -1 = no stock row
    public static final int[] STOCK_VALUES = { -1, 0, 5 };

    public static final int UNIT_SOLD = 0;

    /* ================= LOGICAL CHANNELS ================= */
    public static final List<String> LOGICAL_CHANNELS =
            List.of("ARRIVAL", "DEPARTURE", "NONTRAVELLER");

    /* ================= UPCOMING CHANNELS ================= */
    public static final String UPCOMING_ALL       = "ALL";
    public static final String UPCOMING_ALL_STAFF = "ALL_STAFF";

    /* ================= DUTY DEFAULTS ================= */
    public static final boolean DUTY_APPLICABLE = true;
    public static final boolean DUTY_ABS_TR = true;
    public static final boolean DUTY_ABS_NT = true;
}
