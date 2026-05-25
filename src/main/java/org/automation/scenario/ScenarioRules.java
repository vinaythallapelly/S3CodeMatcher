package org.automation.scenario;

public final class ScenarioRules {

    private ScenarioRules() {}

    public static boolean isValid(
            boolean hasOrigin,
            boolean hasDiscountPrice,
            int discountStock,
            boolean hasCustomerDiscount,
            boolean hasStaffDiscount,
            int staffStock
    ) {
        // Discount price REQUIRES origin price
        if (hasDiscountPrice && !hasOrigin) return false;

        // Stock without discount price is meaningless
        if (discountStock >= 0 && !hasDiscountPrice) return false;

        // Staff stock requires staff discount
        if (staffStock >= 0 && !hasStaffDiscount) return false;

        return true;
    }
}
