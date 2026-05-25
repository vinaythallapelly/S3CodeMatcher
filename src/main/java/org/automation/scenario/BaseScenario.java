package org.automation.scenario;

public enum BaseScenario {

    OFFER_ONLY(false, false, false, false, false),
    CHANNEL_ONLY(true, false, false, false, true),
    DISCOUNT_ONLY(false, true, false, false, true),
    UPCOMING_ONLY(false, false, true, false, true),

    OFFER_CHANNEL(true, false, false, true, true),
    OFFER_DISCOUNT(false, true, false, true, true),
    OFFER_UPCOMING(false, false, true, true, true),

    OFFER_CHANNEL_DISCOUNT(true, true, false, true, true),
    ALL(true, true, true, true, true);

    public final boolean hasChannel;
    public final boolean hasDiscount;
    public final boolean hasUpcoming;
    public final boolean requiresOriginPrice;
    public final boolean staff;

    BaseScenario(
            boolean ch,
            boolean disc,
            boolean upc,
            boolean origin,
            boolean staff
    ) {
        this.hasChannel = ch;
        this.hasDiscount = disc;
        this.hasUpcoming = upc;
        this.requiresOriginPrice = origin;
        this.staff = staff;
    }
}
