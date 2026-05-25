package org.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ConsignmentRecord {

    public String code;
    public String Merchant;
    public String OrderDateTime;
    public String DeliveryDate;
    public String DeliveryTime;
    public String ShippedDate;
    public String Carrier;
    public String DeliveryMode;

    public int TotalMerchant;
    public int TotalOrderline;
    public int TotalQty;

    public String OrderStatus;
    public String ASNStatus;
    public String ASNCloseDate;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMerchant() {
        return Merchant;
    }

    public void setMerchant(String merchant) {
        Merchant = merchant;
    }

    public String getOrderDateTime() {
        return OrderDateTime;
    }

    public void setOrderDateTime(String orderDateTime) {
        OrderDateTime = orderDateTime;
    }

    public String getDeliveryDate() {
        return DeliveryDate;
    }

    public void setDeliveryDate(String deliveryDate) {
        DeliveryDate = deliveryDate;
    }

    public String getDeliveryTime() {
        return DeliveryTime;
    }

    public void setDeliveryTime(String deliveryTime) {
        DeliveryTime = deliveryTime;
    }

    public String getShippedDate() {
        return ShippedDate;
    }

    public void setShippedDate(String shippedDate) {
        ShippedDate = shippedDate;
    }

    public String getCarrier() {
        return Carrier;
    }

    public void setCarrier(String carrier) {
        Carrier = carrier;
    }

    public String getDeliveryMode() {
        return DeliveryMode;
    }

    public void setDeliveryMode(String deliveryMode) {
        DeliveryMode = deliveryMode;
    }

    public int getTotalMerchant() {
        return TotalMerchant;
    }

    public void setTotalMerchant(int totalMerchant) {
        TotalMerchant = totalMerchant;
    }

    public int getTotalOrderline() {
        return TotalOrderline;
    }

    public void setTotalOrderline(int totalOrderline) {
        TotalOrderline = totalOrderline;
    }

    public int getTotalQty() {
        return TotalQty;
    }

    public void setTotalQty(int totalQty) {
        TotalQty = totalQty;
    }

    public String getOrderStatus() {
        return OrderStatus;
    }

    public void setOrderStatus(String orderStatus) {
        OrderStatus = orderStatus;
    }

    public String getASNStatus() {
        return ASNStatus;
    }

    public void setASNStatus(String ASNStatus) {
        this.ASNStatus = ASNStatus;
    }

    public String getASNCloseDate() {
        return ASNCloseDate;
    }

    public void setASNCloseDate(String ASNCloseDate) {
        this.ASNCloseDate = ASNCloseDate;
    }
}