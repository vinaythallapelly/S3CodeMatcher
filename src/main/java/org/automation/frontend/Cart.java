package org.automation.frontend;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;
import com.microsoft.playwright.options.WaitUntilState;
import org.automation.EnvConfig;

import java.util.Map;

public class Cart {

    private Cart(){}

    public static void goToCartPage(Page page, EnvConfig envConfig) {
        page.navigate(envConfig.cartPage(),
                new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));

        page.locator("text=My Shopping Bag").waitFor();

    }

    public static void goToCheckoutPage(Page page, EnvConfig envConfig) {
        page.navigate(envConfig.checkoutPage(),
                new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));

        page.locator("text=Checkout").waitFor();
    }

    public static void saveAndContinue(Page page) {

        Locator saveBtn = page.locator(
                "[data-test-id='user_details_form:submit'], " +
                        "[data-test-id='order_info:submit']"
        ).first();

        // Wait until button is attached & visible
        saveBtn.waitFor(new Locator.WaitForOptions()
                .setState(WaitForSelectorState.VISIBLE)
                .setTimeout(20_000)
        );

        // Wait until it becomes enabled (API / validation completed)
        page.waitForCondition(
                saveBtn::isEnabled,
                new Page.WaitForConditionOptions().setTimeout(20_000)
        );

        saveBtn.scrollIntoViewIfNeeded();
        saveBtn.click();
    }
}
