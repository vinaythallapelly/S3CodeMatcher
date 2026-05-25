package org.automation.frontend;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.automation.enums.CollectionType;
import org.automation.enums.TravellerMode;

public class PDP {

    private static final double TIMEOUT = 10000;

    private PDP(){}

    public static void selectCollectionPointAndAddToBag(Page page, TravellerMode travellerMode, CollectionType collectionType){
        handleCollectionPoint(page, travellerMode, collectionType);
        addToBag(page);
    }

    public static void handleCollectionPoint(Page page, TravellerMode travellerMode, CollectionType collectionType) {
        selectTravellerMode(page, travellerMode);
        selectCollectionOption(page, travellerMode, collectionType);

        System.out.println("✅ Collection selected: " + travellerMode + " / " + collectionType);
    }

    private static void selectTravellerMode(Page page, TravellerMode mode) {

        String labelText = (mode == TravellerMode.TRAVELLER)
                ? "Traveller"
                : "Non-Traveller";

        // Scope ONLY to the traveller selector container
        Locator travellerSection = page.locator("div.product-inputwrapper").first();

        // Click LABEL (not input)
        Locator radioLabel = travellerSection
                .locator("label")
                .filter(new Locator.FilterOptions().setHasText(labelText))
                .first();

        radioLabel.waitFor(new Locator.WaitForOptions().setTimeout(TIMEOUT));

        // Click only if not already selected
        Locator radioInput = radioLabel.locator("input[type='radio']");
        if (!radioInput.isChecked()) {
            radioLabel.scrollIntoViewIfNeeded();
            radioLabel.click();
        }

        // ✅ Wait for collection buttons to update based on mode
        String collectionPrefix = (mode == TravellerMode.TRAVELLER)
                ? "traveller:"
                : "non_traveller:";

        page.locator("button[data-test-id^='" + collectionPrefix + "']:visible")
                .first()
                .waitFor(new Locator.WaitForOptions().setTimeout(TIMEOUT));
    }

    private static void selectCollectionOption(
            Page page,
            TravellerMode travellerMode,
            CollectionType collectionType) {

        String dataTestId = switch (collectionType) {
            case DEPARTURE -> {
                assertTraveller(travellerMode);
                yield "traveller:departure";
            }
            case ARRIVAL -> {
                assertTraveller(travellerMode);
                yield "traveller:arrival";
            }
            case HOMEDELIVERYTRAVELLER -> {
                assertTraveller(travellerMode);
                yield "traveller:delivery";
            }
            case HOMEDELIVERYNONTRAVELLER -> {
                assertNonTraveller(travellerMode);
                yield "non_traveller:delivery";
            }
            case LANDSIDE -> {
                assertNonTraveller(travellerMode);
                yield "non_traveller:landside";
            }
        };

        // 🔥 IMPORTANT: visible-only
        Locator button = page.locator("button[data-test-id='" + dataTestId + "']:visible");

        button.waitFor(new Locator.WaitForOptions().setTimeout(TIMEOUT));

        if (button.isDisabled()) {
            System.out.println("❌ Collection option disabled: " + collectionType);
            page.pause();
        }

        button.scrollIntoViewIfNeeded();
        button.click();
    }

    private static void assertTraveller(TravellerMode mode) {
        if (mode != TravellerMode.TRAVELLER) {
            throw new IllegalArgumentException("❌ This option is only valid for TRAVELLER");
        }
    }

    private static void assertNonTraveller(TravellerMode mode) {
        if (mode != TravellerMode.NON_TRAVELLER) {
            throw new IllegalArgumentException("❌ This option is only valid for NON_TRAVELLER");
        }
    }

    private static void addToBag(Page page) {
        page.locator("button:has-text('ADD TO BAG')").first().click();
    }
}
