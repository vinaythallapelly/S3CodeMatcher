package org.automation.scenario;

import java.math.BigDecimal;

/**
 * Offer model mapped from scenario JSON
 * Impex coverage:
 * id[unique=true];
 * price;originPrice;totalPrice;
 * discountPrice;discountStartDate;discountEndDate;
 * discountCommittedStock;discountCommittedStockPriceID;
 * discountUnitSold;availableDiscountCommittedStock;
 * staffPrice;staffPriceStartDate;staffPriceEndDate;
 * staffDiscountCommittedStock;staffDiscountCommittedStockPriceID;
 * staffDiscountUnitSold;availableStaffDiscountCommittedStock
 */
public class Offer {

    // ---------- ID / IDENTIFIERS ----------
    private String id;
    private String offerSKU;
    private String productCode;

    // ---------- BASE PRICES ----------
    private BigDecimal price;
    private BigDecimal originPrice;
    private BigDecimal totalPrice;

    // ---------- DISCOUNT (CUSTOMER) ----------
    private BigDecimal discountPrice;
    private String discountStartDate;
    private String discountEndDate;
    private String discountCommittedStockPriceID;
    private Integer discountCommittedStock;
    private Integer discountUnitSold;
    private Integer availableDiscountCommittedStock;

    // ---------- STAFF DISCOUNT ----------
    private BigDecimal staffPrice;
    private String staffPriceStartDate;
    private String staffPriceEndDate;
    private String staffDiscountCommittedStockPriceID;
    private Integer staffDiscountCommittedStock;
    private Integer staffDiscountUnitSold;
    private Integer availableStaffDiscountCommittedStock;

    // ---------- GST FLAGS ----------
    private Boolean gstAbsorbedTraveller;
    private Boolean gstAbsorbedNonTraveller;

    // ---------- DUTY FLAGS ----------
    private Boolean dutyApplicable;
    private BigDecimal dutyAmount;
    private Boolean dutyAbsorbedTraveller;
    private Boolean dutyAbsorbedNonTraveller;

    // ---------- STATE ----------
    private Boolean active;

    // ================== GETTERS ==================

    public String getId() {
        return id;
    }

    public String getOfferSKU() {
        return offerSKU;
    }

    public String getProductCode() {
        return productCode;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getOriginPrice() {
        return originPrice;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public BigDecimal getDiscountPrice() {
        return discountPrice;
    }

    public String getDiscountStartDate() {
        return discountStartDate;
    }

    public String getDiscountEndDate() {
        return discountEndDate;
    }

    public String getDiscountCommittedStockPriceID() {
        return discountCommittedStockPriceID;
    }

    public Integer getDiscountCommittedStock() {
        return discountCommittedStock;
    }

    public Integer getDiscountUnitSold() {
        return discountUnitSold;
    }

    public Integer getAvailableDiscountCommittedStock() {
        return availableDiscountCommittedStock;
    }

    public BigDecimal getStaffPrice() {
        return staffPrice;
    }

    public String getStaffPriceStartDate() {
        return staffPriceStartDate;
    }

    public String getStaffPriceEndDate() {
        return staffPriceEndDate;
    }

    public String getStaffDiscountCommittedStockPriceID() {
        return staffDiscountCommittedStockPriceID;
    }

    public Integer getStaffDiscountCommittedStock() {
        return staffDiscountCommittedStock;
    }

    public Integer getStaffDiscountUnitSold() {
        return staffDiscountUnitSold;
    }

    public Integer getAvailableStaffDiscountCommittedStock() {
        return availableStaffDiscountCommittedStock;
    }

    public Boolean getGstAbsorbedTraveller() {
        return gstAbsorbedTraveller;
    }

    public Boolean getGstAbsorbedNonTraveller() {
        return gstAbsorbedNonTraveller;
    }

    public Boolean getDutyApplicable() {
        return dutyApplicable;
    }

    public BigDecimal getDutyAmount() {
        return dutyAmount;
    }

    public Boolean getDutyAbsorbedTraveller() {
        return dutyAbsorbedTraveller;
    }

    public Boolean getDutyAbsorbedNonTraveller() {
        return dutyAbsorbedNonTraveller;
    }

    public Boolean getActive() {
        return active;
    }

    // ================== SETTERS ==================

    public void setId(String id) {
        this.id = id;
    }

    public void setOfferSKU(String offerSKU) {
        this.offerSKU = offerSKU;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public void setOriginPrice(BigDecimal originPrice) {
        this.originPrice = originPrice;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public void setDiscountPrice(BigDecimal discountPrice) {
        this.discountPrice = discountPrice;
    }

    public void setDiscountStartDate(String discountStartDate) {
        this.discountStartDate = discountStartDate;
    }

    public void setDiscountEndDate(String discountEndDate) {
        this.discountEndDate = discountEndDate;
    }

    public void setDiscountCommittedStockPriceID(String discountCommittedStockPriceID) {
        this.discountCommittedStockPriceID = discountCommittedStockPriceID;
    }

    public void setDiscountCommittedStock(Integer discountCommittedStock) {
        this.discountCommittedStock = discountCommittedStock;
    }

    public void setDiscountUnitSold(Integer discountUnitSold) {
        this.discountUnitSold = discountUnitSold;
    }

    public void setAvailableDiscountCommittedStock(Integer availableDiscountCommittedStock) {
        this.availableDiscountCommittedStock = availableDiscountCommittedStock;
    }

    public void setStaffPrice(BigDecimal staffPrice) {
        this.staffPrice = staffPrice;
    }

    public void setStaffPriceStartDate(String staffPriceStartDate) {
        this.staffPriceStartDate = staffPriceStartDate;
    }

    public void setStaffPriceEndDate(String staffPriceEndDate) {
        this.staffPriceEndDate = staffPriceEndDate;
    }

    public void setStaffDiscountCommittedStockPriceID(String staffDiscountCommittedStockPriceID) {
        this.staffDiscountCommittedStockPriceID = staffDiscountCommittedStockPriceID;
    }

    public void setStaffDiscountCommittedStock(Integer staffDiscountCommittedStock) {
        this.staffDiscountCommittedStock = staffDiscountCommittedStock;
    }

    public void setStaffDiscountUnitSold(Integer staffDiscountUnitSold) {
        this.staffDiscountUnitSold = staffDiscountUnitSold;
    }

    public void setAvailableStaffDiscountCommittedStock(Integer availableStaffDiscountCommittedStock) {
        this.availableStaffDiscountCommittedStock = availableStaffDiscountCommittedStock;
    }

    public void setGstAbsorbedTraveller(Boolean gstAbsorbedTraveller) {
        this.gstAbsorbedTraveller = gstAbsorbedTraveller;
    }

    public void setGstAbsorbedNonTraveller(Boolean gstAbsorbedNonTraveller) {
        this.gstAbsorbedNonTraveller = gstAbsorbedNonTraveller;
    }

    public void setDutyApplicable(Boolean dutyApplicable) {
        this.dutyApplicable = dutyApplicable;
    }

    public void setDutyAmount(BigDecimal dutyAmount) {
        this.dutyAmount = dutyAmount;
    }

    public void setDutyAbsorbedTraveller(Boolean dutyAbsorbedTraveller) {
        this.dutyAbsorbedTraveller = dutyAbsorbedTraveller;
    }

    public void setDutyAbsorbedNonTraveller(Boolean dutyAbsorbedNonTraveller) {
        this.dutyAbsorbedNonTraveller = dutyAbsorbedNonTraveller;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}