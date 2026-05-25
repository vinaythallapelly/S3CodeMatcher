package org.automation.scenario;

public final class ScenarioIdBuilder {

    private ScenarioIdBuilder() {}

    public static String build(
            boolean hasOrigin,
            boolean hasDiscount,
            int discountStock,
            boolean hasCustDisc,
            boolean hasStaffDisc,
            int staffStock,
            boolean gstTr,
            boolean gstNt
    ) {

        StringBuilder id = new StringBuilder("PRICE");

        if (hasOrigin)      id.append("_ORIGIN");
        if (hasDiscount)    id.append("_DISC");

        if (discountStock >= 0)
            id.append("_DISCSTOCK").append(discountStock);

        if (hasCustDisc)  id.append("_CUSTDISC");
        if (hasStaffDisc) id.append("_STAFFDISC");

        if (staffStock >= 0)
            id.append("_STAFFSTOCK").append(staffStock);

        id.append("_GST_TR_").append(gstTr ? "ABS" : "ADD");
        id.append("_NT_").append(gstNt ? "ABS" : "ADD");

        return id.toString();
    }
}
