package org.automation.scenario;

import java.math.BigDecimal;
import java.util.Date;

public class ChannelPricing {

    // ---------- ID / RELATION ----------
    private String channelCode;   // mandatory, unique
    private String offerId;       // reference to Offer.id (instead of Hybris relation)

    // ---------- BASE PRICES ----------
    private BigDecimal price;
    private BigDecimal originPrice;
    private BigDecimal discountPrice;

    // ---------- DISCOUNT WINDOW ----------
    private String discountStartDate;
    private String discountEndDate;


    // ---------- STOCK ----------
    private String priceID;
    private Integer committedStock;
    private Integer availableCommittedStock;
    private Integer unitSold;

    public String getChannelCode() {
        return channelCode;
    }

    public void setChannelCode(String channelCode) {
        this.channelCode = channelCode;
    }

    public String getOfferId() {
        return offerId;
    }

    public void setOfferId(String offerId) {
        this.offerId = offerId;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getOriginPrice() {
        return originPrice;
    }

    public void setOriginPrice(BigDecimal originPrice) {
        this.originPrice = originPrice;
    }

    public BigDecimal getDiscountPrice() {
        return discountPrice;
    }

    public void setDiscountPrice(BigDecimal discountPrice) {
        this.discountPrice = discountPrice;
    }

    public String getDiscountStartDate() {
        return discountStartDate;
    }

    public void setDiscountStartDate(String discountStartDate) {
        this.discountStartDate = discountStartDate;
    }

    public String getDiscountEndDate() {
        return discountEndDate;
    }

    public void setDiscountEndDate(String discountEndDate) {
        this.discountEndDate = discountEndDate;
    }

    public String getPriceID() {
        return priceID;
    }

    public void setPriceID(String priceID) {
        this.priceID = priceID;
    }

    public Integer getCommittedStock() {
        return committedStock;
    }

    public void setCommittedStock(Integer committedStock) {
        this.committedStock = committedStock;
    }

    public Integer getAvailableCommittedStock() {
        return availableCommittedStock;
    }

    public void setAvailableCommittedStock(Integer availableCommittedStock) {
        this.availableCommittedStock = availableCommittedStock;
    }

    public Integer getUnitSold() {
        return unitSold;
    }

    public void setUnitSold(Integer unitSold) {
        this.unitSold = unitSold;
    }
}
