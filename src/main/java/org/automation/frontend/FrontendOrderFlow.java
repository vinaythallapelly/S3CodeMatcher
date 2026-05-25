package org.automation.frontend;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitUntilState;
import org.apache.commons.collections4.CollectionUtils;
import org.automation.*;
import org.automation.browser.BrowserTools;
import org.automation.enums.CollectionType;
import org.automation.enums.DeliveryType;
import org.automation.enums.Environment;
import org.automation.enums.TravellerMode;
import org.automation.checkout.Checkout;
import org.automation.login.Login;
import org.automation.payment.Payments;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class FrontendOrderFlow {

    private static final String CONFIG_FILE = "src/main/resources/config-sit.txt";
    private static final double TIMEOUT = 10000;

    public static void main(String[] args) {

        // -------- Load configuration --------
        Map<String, String> cfg = ConfigLoader.load(CONFIG_FILE);

        Environment env = Environment.valueOf(cfg.get("env"));
        EnvConfig envConfig = EnvConfig.frontEnd(env, cfg.getOrDefault("locale", "en"));

        boolean headless = Boolean.parseBoolean(cfg.getOrDefault("headless", "false"));

        try (Playwright playwright = Playwright.create()) {

            Browser browser = BrowserTools.launchBrowser(playwright, headless, 150);
            BrowserContext context = BrowserTools.getBrowserContext(browser, cfg);
            Page page = BrowserTools.getNewPage(context);

            openStorefront(page, envConfig.homePage());
            takeScreenshot(page, "01_home.png");

            // LOGIN ONLY IF REGISTERED
            if ("REGISTERED".equalsIgnoreCase(cfg.get("user.type"))) {
                String userRole = cfg.get("user.role");   // STAFF / MOP
                Login.loginUser(page,
                        cfg.get("STAFF".equals(userRole) ? "auth.staff.email" : "auth.mop.email"),
                        cfg.get("STAFF".equals(userRole) ? "auth.staff.password" : "auth.mop.password"));
            }

            List<String> productCodes = Arrays.stream(
                            cfg.getOrDefault("product.codes", "").split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
            if(CollectionUtils.isNotEmpty(productCodes)) {
                searchAndOpenPDP(page, productCodes.get(0));
            }else {
                navigateToCategory(page, envConfig, cfg.getOrDefault("category.code", "beauty"));
                handlePLP(page);
                openFirstProductFromPLP(page);
            }
            verifyPDP(page);

            CollectionType collectionType = CollectionType.valueOf(cfg.getOrDefault("collection.type", "ARRIVAL"));
            PDP.selectCollectionPointAndAddToBag(page,
                    TravellerMode.valueOf(cfg.getOrDefault("traveller.mode", "TRAVELLER")),
                    collectionType);
            takeScreenshot(page, "04_added_to_bag.png");

            Cart.goToCartPage(page, envConfig);
            takeScreenshot(page, "05_cart.png");

            Cart.goToCheckoutPage(page, envConfig);
            takeScreenshot(page, "06_checkout.png");

            Cart.saveAndContinue(page);
            takeScreenshot(page, "07_checkout_2.png");

            if(CollectionType.ARRIVAL.equals(collectionType) || CollectionType.DEPARTURE.equals(collectionType) || CollectionType.HOMEDELIVERYTRAVELLER.equals(collectionType)) {
                Checkout.fillFlightDetails(page, cfg);
            }
            if(CollectionType.ARRIVAL.equals(collectionType) || CollectionType.DEPARTURE.equals(collectionType)) {
                Cart.saveAndContinue(page);
            }

            if (collectionType == CollectionType.HOMEDELIVERYTRAVELLER ||
                    collectionType == CollectionType.HOMEDELIVERYNONTRAVELLER) {

                DeliveryType deliveryType = DeliveryType.valueOf(cfg.getOrDefault("delivery.type", "ANY"));

                Checkout.selectDeliveryOption(page, deliveryType);
                Checkout.addNewAddress(page, cfg);
                Cart.saveAndContinue(page);
            }


            Payments.completeCreditCardPayment(page, cfg);
            Payments.waitForOtpPage(page);
            Payments.completeOtpVerification(page, cfg.getOrDefault("otp", "123456"));

            waitForOrderResult(page);
            waitForOrderConfirmationFullyLoaded(page);

            takeScreenshot(page, "08_order_placed.png");

            page.pause();
            browser.close();
        }
    }

    private static void openStorefront(Page page, String homeUrl) {
        page.navigate(homeUrl,
                new Page.NavigateOptions()
                        .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                        .setTimeout(TIMEOUT)
        );
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
    }

    private static void navigateToCategory(Page page, EnvConfig envConfig, String categoryCode) {
        page.navigate(envConfig.categoryPage(categoryCode));
        page.waitForSelector("text=Filter Results");
    }

    private static void handlePLP(Page page) {
        page.waitForSelector("text=Filter Results");
    }

    private static void openFirstProductFromPLP(Page page) {
        Locator product = page.locator("a[href*='/product/']").first();

        product.waitFor(new Locator.WaitForOptions().setTimeout(TIMEOUT));
        product.scrollIntoViewIfNeeded();
        product.click();
        page.waitForURL(url -> url.contains("/product"), new Page.WaitForURLOptions().setTimeout(TIMEOUT));
    }

    public static boolean searchAndOpenPDP(Page page, String code) {

        Locator searchInput = page.locator("[data-selenium-id='search-input-box']");

        searchInput.waitFor();
        searchInput.fill("");
        searchInput.fill(code);
        searchInput.press("Enter");

        // Wait for either PDP OR search results
        page.waitForCondition(
                () -> page.url().contains("/product") || page.locator("a[href*='/product/']").first().isVisible(),
                new Page.WaitForConditionOptions().setTimeout(10_000)
        );

        // Case 1: direct PDP
        if (page.url().contains("/product")) {
            return true;
        }

        // Case 2: search result → open first PDP
        Locator firstResult = page.locator("a[href*='/product/']").first();
        if (firstResult.isVisible()) {
            firstResult.click();
            page.waitForURL(url -> url.contains("/product"));
            return true;
        }

        return false;
    }

    private static void verifyPDP(Page page) {
        page.waitForSelector("text=ADD TO BAG");
    }

    /* ===================== UTIL ===================== */

    private static void takeScreenshot(Page page, String fileName) {
        page.screenshot(new Page.ScreenshotOptions()
                .setPath(Paths.get("screenshots/" + fileName))
                .setFullPage(true));
    }

    public static void waitForOrderResult(Page page) {

        page.waitForURL(
                url -> url.contains("/order-confirmation") || url.contains("/order-failed"),
                new Page.WaitForURLOptions().setTimeout(120_000)
        );

        String finalUrl = page.url();

        if (finalUrl.contains("/order-confirmation")) {
            System.out.println("🎉 Order placed successfully");
        } else if (finalUrl.contains("/order-failed")) {
            System.out.println("❌ Order failed");
            page.pause();
        }
    }

    public static void waitForOrderConfirmationFullyLoaded(Page page) {

        // Wait for actual confirmation text (not skeleton)
        Locator orderNumber = page.locator("text=Your Order Number:");

        orderNumber.waitFor(new Locator.WaitForOptions()
                .setTimeout(TIMEOUT));

        System.out.println("✅ Order confirmation fully loaded (no skeleton)");
    }
}
