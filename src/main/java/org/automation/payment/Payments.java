package org.automation.payment;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import java.util.Map;

public class Payments {
    Payments(){}

    public static void completeCreditCardPayment(Page page, Map<String, String> cfg) {

        page.locator("[data-test-id='payment_type:credit_card']").waitFor();
        page.locator("[data-test-id='payment_type:credit_card']").check();

        page.locator("[data-test-id='payment_type:new_credit_card']").waitFor();
        page.locator("[data-test-id='payment_type:new_credit_card']").click();

        page.locator("[data-test-id='payment-card-name']").fill(cfg.getOrDefault("cardName", "Vinay"));
        page.locator("[data-test-id='new_credit_card:number']").fill(cfg.getOrDefault("cardNumber", "4111111111111111"));
        selectFutureMonth(page);
        selectFutureYear(page);
        page.locator("[data-test-id='payment-card-cvc']").fill(cfg.getOrDefault("cvc", "123"));

        Locator saveCard = page.locator("[data-test-id='checkout-payment-card-save']");
        if (saveCard.isChecked()) {
            saveCard.uncheck();
        }

        Locator placeOrderBtn = page.locator("button:has-text('PLACE ORDER')");

        placeOrderBtn.waitFor();
        placeOrderBtn.click();

        System.out.println("⏸ Waiting for OTP / 3DS authentication");
    }

    private static void selectFutureMonth(Page page) {

        Locator month = page.locator("[data-test-id='payment-card-month']");
        month.waitFor();
        month.fill("3");
        month.press("Enter");

        System.out.println("✅ Month selected");
    }

    private static void selectFutureYear(Page page) {

        Locator year = page.locator("[data-test-id='payment-card-year']");
        year.waitFor();
        year.fill("9");
        year.press("Enter");

        System.out.println("✅ Year selected");
    }

    public static void waitForOtpPage(Page page) {

        // 2C2P OTP input = strongest signal that page is ready
        Locator otpInput = page.locator("input[name='challengeDataEntry']");

        otpInput.waitFor(new Locator.WaitForOptions().setTimeout(60000));

        System.out.println("✅ OTP page loaded");
    }

    public static void completeOtpVerification(Page page, String otp) {

        // Wait for OTP input (3DS / 2C2P page)
        Locator otpInput = page.locator("input[name='challengeDataEntry']");
        otpInput.waitFor(new Locator.WaitForOptions().setTimeout(60000));

        otpInput.click();
        otpInput.fill(otp);

        // Click the correct Submit button
        Locator submitBtn = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Submit"));
        submitBtn.waitFor(new Locator.WaitForOptions().setTimeout(30000));

        submitBtn.click();

        System.out.println("✅ OTP submitted successfully");
    }
}
