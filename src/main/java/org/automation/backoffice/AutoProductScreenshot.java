package org.automation.backoffice;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.automation.EnvConfig;
import org.automation.enums.Environment;

import java.nio.file.*;
import java.util.List;

public class AutoProductScreenshot {

    private static final String ENV = "SIT";
    private static final String OKTA_USERNAME = "thallapellyvinay.changiairport";
    private static final String OKTA_PASSWORD = "Okta@UAT_01022025";

    public static void main(String[] args) throws Exception {

        List<String> productCodes =
                Files.readAllLines(Paths.get("src/main/resources/products.txt"));

        try (Playwright playwright = Playwright.create()) {

            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setHeadless(false)
                            .setSlowMo(200)   // SAP needs this
            );

            BrowserContext context = browser.newContext(
                    new Browser.NewContextOptions()
                            .setViewportSize(1300, 1000)
            );

            Page page = context.newPage();

            // ================= LOGIN =================
            page.navigate("https://sb-commerce-uat.ishopchangi.com/backoffice/");

            page.getByPlaceholder("Enter user name").fill("thallapelly.vinay");
            page.getByPlaceholder("Enter password").fill("thallapelly.vinay");

            page.getByRole(AriaRole.BUTTON,
                            new Page.GetByRoleOptions().setName("Sign In"))
                    .click();

            page.waitForLoadState(LoadState.NETWORKIDLE);

            // Optional PROCEED
            try {
                page.getByRole(AriaRole.BUTTON,
                                new Page.GetByRoleOptions().setName("PROCEED"))
                        .waitFor(new Locator.WaitForOptions().setTimeout(10000));

                page.getByRole(AriaRole.BUTTON,
                                new Page.GetByRoleOptions().setName("PROCEED"))
                        .click();

                page.waitForLoadState(LoadState.NETWORKIDLE);
            } catch (PlaywrightException e) {
                // PROCEED not shown – safe to ignore
            }

            page.waitForLoadState(LoadState.NETWORKIDLE);

            // ================= OPEN PRODUCTS =================
            // Filter left navigation
            page.getByPlaceholder("Filter tree").fill("products");
            page.waitForTimeout(1500);

            // Click Products using visible text (SAP-safe)
            Locator productsNode =
                    page.locator("span:has-text('Products')").first();
            productsNode.waitFor(new Locator.WaitForOptions().setTimeout(20000));
            productsNode.click();

            // ================= FIND PRODUCTS IFRAME =================
            Frame productsFrame = resolveProductsContext(page);

            // Ensure grid loaded
            productsFrame.waitForSelector(
                    "input[placeholder='Type to search']",
                    new Frame.WaitForSelectorOptions().setTimeout(20000)
            );

            // ================= LOOP PRODUCTS =================
            for (String code : productCodes) {
                System.out.println("Processing: " + code);

                try {
                    Frame frame = resolveProductsContext(page);

                    Locator searchBox;
                    Locator productRow;

                    if (frame != null) {
                        // iframe-based SAP
                        searchBox = frame.locator("input[placeholder='Type to search']");
                        searchBox.waitFor(new Locator.WaitForOptions().setTimeout(15000));
                        searchBox.click();
                        searchBox.fill("");
                        searchBox.type(code, new Locator.TypeOptions().setDelay(100));
                        searchBox.press("Enter");

                        frame.waitForSelector("text=" + code,
                                new Frame.WaitForSelectorOptions().setTimeout(20000));

                        productRow = frame.locator("text=" + code).first();
                        productRow.click();

                    } else {
                        // non-iframe SAP (YOUR CASE)
                        searchBox = page.locator("input[placeholder='Type to search']");
                        searchBox.waitFor(new Locator.WaitForOptions().setTimeout(15000));
                        searchBox.click();
                        searchBox.fill("");
                        searchBox.type(code, new Locator.TypeOptions().setDelay(100));
                        searchBox.press("Enter");

                        page.waitForSelector("text=" + code,
                                new Page.WaitForSelectorOptions().setTimeout(20000));

                        productRow = page.locator("text=" + code).first();
                        productRow.click();
                    }

                    page.waitForTimeout(3000);

                    page.screenshot(new Page.ScreenshotOptions()
                            .setPath(Paths.get("screenshots/" + code + ".png"))
                            .setFullPage(true));

                } catch (Exception e) {
                    System.out.println("❌ Failed product: " + code);
                }
            }

            browser.close();
        }
    }

    private static Frame resolveProductsContext(Page page) {
        // Try iframe first
        for (int i = 0; i < 20; i++) {
            for (Frame frame : page.frames()) {
                if (!frame.url().equals("about:blank")) {
                    return frame; // valid content frame
                }
            }
            page.waitForTimeout(500);
        }
        // Fallback → no iframe, use main page
        return null;
    }

    public static void openBackOffice(Page page) {
        try {
            page.navigate(EnvConfig.backOfficeUrl(Environment.valueOf(ENV)));
            page.getByLabel("Username").fill(OKTA_USERNAME);
            page.getByLabel("Password").fill(OKTA_PASSWORD);

            Locator loginBtn = page.locator("input[type='submit'][value='Sign in']");
            loginBtn.waitFor(new Locator.WaitForOptions().setTimeout(15000));
            loginBtn.click();

            Locator oktaPush = page.locator("a[aria-label='Select to get a push notification to the Okta Verify app.']");

            oktaPush.waitFor(new Locator.WaitForOptions()
                    .setState(WaitForSelectorState.VISIBLE)
                    .setTimeout(20000));

            oktaPush.click();

            clickProceedIfVisible(page);
        } catch (Exception e) {
            System.err.println("Boss something I'm not able to handle backoffice can you please handle manually...run");
            page.pause();
        }
    }

    public static void clickProceedIfVisible(Page page) {
        try {
            page.waitForLoadState(LoadState.NETWORKIDLE);

            Locator proceedBtn = page.getByRole(
                    AriaRole.BUTTON,
                    new Page.GetByRoleOptions().setName("PROCEED")
            );

            proceedBtn.waitFor(new Locator.WaitForOptions()
                    .setState(WaitForSelectorState.VISIBLE)
                    .setTimeout(15000));

            proceedBtn.click();
            page.waitForLoadState(LoadState.NETWORKIDLE);
        } catch (Exception e) {

            // ---------- SHOW WARNING ON UI ----------
            page.evaluate("""
                        () => {
                            const banner = document.createElement('div');
                            banner.innerText = '⚠️ PROCEED button not found. Please continue manually.';
                            banner.style.position = 'fixed';
                            banner.style.top = '10px';
                            banner.style.left = '50%';
                            banner.style.transform = 'translateX(-50%)';
                            banner.style.background = '#ffcc00';
                            banner.style.color = '#000';
                            banner.style.padding = '10px 20px';
                            banner.style.fontSize = '14px';
                            banner.style.fontWeight = 'bold';
                            banner.style.zIndex = '99999';
                            banner.style.borderRadius = '6px';
                            banner.style.boxShadow = '0 2px 6px rgba(0,0,0,0.3)';
                            document.body.appendChild(banner);
                        }
                    """);

            System.err.println("⚠️ PROCEED not visible – manual intervention needed");

            // ---------- PAUSE FOR MANUAL ACTION ----------
            page.pause();
        }
    }
}