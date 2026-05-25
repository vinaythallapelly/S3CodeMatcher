package org.automation.scenario;

import java.util.List;

public class OfferScenario {

    private String scenarioId;
    private String scenarioExplanation;

    private Offer offer;
    private List<ChannelPricing> channels;
    private List<OfferDiscountRow> discounts;
    private List<UpcomingPriceRow> upcomingPrices;

    public String getScenarioId() {
        return scenarioId;
    }

    public String getScenarioExplanation() {
        return scenarioExplanation;
    }

    public Offer getOffer() {
        return offer;
    }

    public List<ChannelPricing> getChannels() {
        return channels;
    }

    public List<OfferDiscountRow> getDiscounts() {
        return discounts;
    }

    public List<UpcomingPriceRow> getUpcomingPrices() {
        return upcomingPrices;
    }
}
