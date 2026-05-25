package org.automation.scenario;

import java.util.Date;

public class OfferDiscountRow {

    // ---------- RELATION / ID ----------
    private String offerId;          // reference to Offer.id
    private String currencyIso;      // e.g. SGD
    private String discountType;     // e.g. PERCENTAGE / ABSOLUTE
    private boolean staff;           // true = staff discount, false = customer

    // ---------- DISCOUNT VALUES ----------
    private Double discountValue;    // mandatory (percent or amount)
    private Double sellingPrice;     // optional override price
    private boolean priceOverride;   // mandatory

    // ---------- DATE WINDOW ----------
    private String startTime;          // mandatory
    private String endTime;            // mandatory

    // ---------- GETTERS ----------
    public String getOfferId() {
        return offerId;
    }

    public String getCurrencyIso() {
        return currencyIso;
    }

    public String getDiscountType() {
        return discountType;
    }

    public boolean isStaff() {
        return staff;
    }

    public Double getDiscountValue() {
        return discountValue;
    }

    public Double getSellingPrice() {
        return sellingPrice;
    }

    public boolean isPriceOverride() {
        return priceOverride;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

}
