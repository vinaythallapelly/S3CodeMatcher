package org.automation.scenario;

public enum GstVariant {
    TT(true, true),
    FF(false, false),
    TF(true, false),
    FT(false, true);

    public final boolean traveller;
    public final boolean nonTraveller;

    GstVariant(boolean tr, boolean nt) {
        this.traveller = tr;
        this.nonTraveller = nt;
    }

    public String suffix() {
        return "_GST_" + (traveller ? "T" : "F") + (nonTraveller ? "T" : "F");
    }
}
