package org.automation.scenario;

import java.math.BigDecimal;
import java.util.Date;

public class UpcomingPriceRow {

    // ---------- RELATION / ID ----------
    private String offerId;          // reference to Offer.id
    private String upcomingPriceID;  // optional identifier
    private String channelCode;       // ARRIVAL / DEPARTURE / NON_TRAVELLER

    // ---------- PRICES ----------
    private BigDecimal price;         // mandatory
    private BigDecimal originPrice;
    private BigDecimal discountPrice;

    // ---------- DATE WINDOW ----------
    private String startDate;           // mandatory
    private String endDate;

    // ---------- STOCK ----------
    private Integer committedStock;
    private Integer availableCommittedStock;
    private Integer unitSold;

    // ---------- GETTERS ----------
    public String getOfferId() {
        return offerId;
    }

    public String getUpcomingPriceID() {
        return upcomingPriceID;
    }

    public String getChannelCode() {
        return channelCode;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getOriginPrice() {
        return originPrice;
    }

    public BigDecimal getDiscountPrice() {
        return discountPrice;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public Integer getCommittedStock() {
        return committedStock;
    }

    public Integer getAvailableCommittedStock() {
        return availableCommittedStock;
    }

    public Integer getUnitSold() {
        return unitSold;
    }

    public void setOfferId(String offerId) {
        this.offerId = offerId;
    }

    public void setUpcomingPriceID(String upcomingPriceID) {
        this.upcomingPriceID = upcomingPriceID;
    }

    public void setChannelCode(String channelCode) {
        this.channelCode = channelCode;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public void setOriginPrice(BigDecimal originPrice) {
        this.originPrice = originPrice;
    }

    public void setDiscountPrice(BigDecimal discountPrice) {
        this.discountPrice = discountPrice;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public void setCommittedStock(Integer committedStock) {
        this.committedStock = committedStock;
    }

    public void setAvailableCommittedStock(Integer availableCommittedStock) {
        this.availableCommittedStock = availableCommittedStock;
    }

    public void setUnitSold(Integer unitSold) {
        this.unitSold = unitSold;
    }
}
