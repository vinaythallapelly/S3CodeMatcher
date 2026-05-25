package org.automation.checkout;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.automation.enums.DeliveryType;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public class Checkout {

    private Checkout(){}

    public static void fillFlightDetails(Page page, Map<String, String> cfg) {

        // Open date picker
        Locator dateInput = page.locator("input[aria-label='Date']");
        dateInput.scrollIntoViewIfNeeded();
        dateInput.click();

        // Calculate target date (today + N days)
        LocalDate targetDate = LocalDate.now().plusDays(Integer.parseInt(cfg.getOrDefault("daysFromToday", "5")));

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH);

        String ariaLabel = targetDate.format(formatter);

        Locator calendarDay = page.locator(
                "td[role='button'][aria-label='" + ariaLabel + "'][aria-disabled='false']"
        );

        calendarDay.waitFor(new Locator.WaitForOptions().setTimeout(10000));
        calendarDay.click();

        selectFlight(page, cfg.getOrDefault("flightPrefix", "TR"));
        confirmFlight(page);

        System.out.println("✅ Departure flight details completed successfully");
    }

    public static void selectDeliveryOption(Page page, DeliveryType preferredType) {

        Locator deliveryCards = page.locator(
                "[data-test-id='delivery-mode-desktop']:visible, " +
                        "[data-test-id='delivery-mode-mobile']:visible"
        );

        deliveryCards.first().waitFor();

        Locator chosen = null;
        int count = deliveryCards.count();

        for (int i = 0; i < count; i++) {
            Locator card = deliveryCards.nth(i);
            String text = card.innerText().toLowerCase();

            if (preferredType == DeliveryType.TIMESLOT && text.contains("timeslot")) {
                chosen = card;
                break;
            }
            if (preferredType == DeliveryType.STANDARD && text.contains("standard")) {
                chosen = card;
                break;
            }
            if (preferredType == DeliveryType.LOCKER && text.contains("locker")) {
                chosen = card;
                break;
            }
            if(preferredType == DeliveryType.ANY){
                chosen = card;
                break;
            }
        }

        if (chosen == null) {
            System.out.println("⚠️ Preferred delivery not found, selecting first available");
            chosen = deliveryCards.first();
        }

        // ✅ CLICK THE CARD, NOT THE RADIO
        chosen.scrollIntoViewIfNeeded();
        chosen.click();

        System.out.println("✅ Delivery option selected: " + preferredType);

        clickSaveOrTimeslot(page);
    }

    public static void addNewAddress(Page page, Map<String, String> cfg){
        page.locator("[data-test-id='new_address_dialog_disclosure']").waitFor();
        page.locator("[data-test-id='new_address_dialog_disclosure']").click();

        page.locator("[data-test-id='new_address:first_name']").fill(cfg.getOrDefault("firstName", "Vinay"));
        page.locator("[data-test-id='new_address:last_name']").fill(cfg.getOrDefault("lastname", "Automation"));
        page.locator("[data-test-id='new_address:postalCode']").fill(cfg.getOrDefault("postalCode", "500005"));
        page.locator("[data-test-id='new_address:postalCode-search']").click();
        waitForPostalAutoFill(page, cfg);
        page.locator("[data-test-id='new_address:unit']").fill(cfg.getOrDefault("unit", "#12-45"));
        page.locator("[data-test-id='new_address:phone_number']").fill(cfg.getOrDefault("phoneNumber", "87654321"));
        page.locator("[data-test-id='new_address:submit']").click();
        page.locator("[data-test-id='address_submit']").click();
    }

    private static void waitForPostalAutoFill(Page page, Map<String, String> cfg) {
        Locator addressLine1 = page.locator("[data-test-id='new_address:addressLine1']");
        try {
            page.waitForCondition(
                    () -> {
                        String value = addressLine1.inputValue();
                        return value != null && !value.isBlank();
                    },
                    new Page.WaitForConditionOptions().setTimeout(5000)
            );
        }
        catch (Exception e){
            System.out.println("⚠️ Postal code entered but not auto pilled block, address line1, 2. So, Manually filling");
            page.locator("[data-test-id='new_address:block']").fill(cfg.getOrDefault("block", "5"));
            page.locator("[data-test-id='new_address:addressLine1']").fill(cfg.getOrDefault("addressLine1", "Changi Village Road"));
            page.locator("[data-test-id='new_address:addressLine2']").fill(cfg.getOrDefault("addressLine2", "CAG"));
        }
    }


    private static void clickSaveOrTimeslot(Page page) {
        Locator actionBtn = page.locator("button[data-test-id='saveButtonText']:visible");

        actionBtn.waitFor(new Locator.WaitForOptions().setTimeout(5000));
        actionBtn.scrollIntoViewIfNeeded();
        actionBtn.click();

        // 🔥 Decide next step based on UI reaction
        if (isTimeslotModalOpened(page)) {
            handleTimeslotSelection(page);
        } else {
            System.out.println("✅ No timeslot required, proceeding.");
        }
    }

    private static boolean isTimeslotModalOpened(Page page) {
        return page.locator("[role='dialog'][data-dialog='true']")
                .filter(new Locator.FilterOptions()
                        .setHasText("Select Timeslot"))
                .count() > 0;
    }

    private static void handleTimeslotSelection(Page page) {
        // Wait for modal
        Locator modal = page.locator("[role='dialog']");
        modal.waitFor();

        // Pick first available time slot
        Locator slots = modal.locator("input[name='availableDates']");
        slots.first().waitFor();
        slots.first().check();

        // Continue
        Locator continueBtn = modal.locator("button[data-test-id='continue-Label']");
        continueBtn.click();

        // Ensure modal disappears
        modal.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN));

        System.out.println("✅ Timeslot selected");
    }

    private static void selectFlight(Page page, String flightPrefix) {

        // Flight input (arrival or departure)
        Locator flightInput = page.locator("input[data-test-id$='flight_number']");

        flightInput.waitFor(new Locator.WaitForOptions().setTimeout(15000));
        flightInput.scrollIntoViewIfNeeded();
        flightInput.click();

        flightInput.fill(flightPrefix);

        page.waitForTimeout(1200);

        // Match flightPrefix + digits (TR + numbers)
        Locator flightOption = page.locator(
                "p:visible"
        ).filter(
                new Locator.FilterOptions()
                        .setHasText(Pattern.compile(flightPrefix + "\\d+"))
        ).first();

        flightOption.waitFor(new Locator.WaitForOptions().setTimeout(15000));
        flightOption.scrollIntoViewIfNeeded();
        flightOption.click();

        // Validate selection actually happened
        page.waitForFunction("() => document.querySelector('input[data-test-id$=\"flight_number\"]').value.length > 2");

        System.out.println("✅ Flight selected properly");
    }

    private static void confirmFlight(Page page) {
        Locator confirmBtn = page.locator(
                "button:has-text('CONFIRM FLIGHT')"
        ).first();

        confirmBtn.waitFor(new Locator.WaitForOptions().setTimeout(10000));
        confirmBtn.scrollIntoViewIfNeeded();
        confirmBtn.click();

        System.out.println("✅ Flight confirmed");
    }
}
