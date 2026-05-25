package org.automation.pricetesting;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.*;
import org.automation.ConfigLoader;
import org.automation.EnvConfig;
import org.automation.browser.BrowserTools;
import org.automation.enums.CollectionType;
import org.automation.enums.Environment;
import org.automation.enums.TravellerMode;
import org.automation.frontend.PDP;
import org.automation.login.Login;
import org.automation.scenario.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PriceTesting {

    // /Users/vinaythallapelly/Downloads
    private static final String ENV = "SIT";
    private static final String FILE_PATH = "src/main/resources/price-scenarios-sit.json";
    private static final String REPORT_PATH = "pricing-report/data/price-scenarios.json";
    private static final String CONFIG_FILE = "src/main/resources/config-sit.txt";
    private static final String SEARCH_BOX = "[data-selenium-id='search-input-box']";
    private static final String PRODUCT_IN_URL = "/product";

    public static void main(String[] args) throws IOException {
        long totalStart = System.nanoTime();

        Files.copy(Paths.get(FILE_PATH),
                Paths.get(REPORT_PATH),
                StandardCopyOption.REPLACE_EXISTING
        );

        try (Playwright playwright = Playwright.create()) {
            Map<String, String> cfg = ConfigLoader.load(CONFIG_FILE);
            Browser browser = BrowserTools.launchBrowser(playwright, false, 150);
            BrowserContext mopContext = BrowserTools.getBrowserContext(browser, cfg);
            BrowserContext staffContext = BrowserTools.getBrowserContext(browser, cfg);
            Page page = BrowserTools.getNewPage(mopContext);
            Page mopUserPage = BrowserTools.getNewPage(mopContext);
            Page staffUserPage = BrowserTools.getNewPage(staffContext);
            goToStorefrontAndWait(mopUserPage);
            goToStorefrontAndWait(staffUserPage);
            Login.loginUser(staffUserPage, cfg.get("auth.staff.email"), cfg.get("auth.staff.password"));
            openHAC(page);
            OfferScenarioFile scenarioFile = ScenarioLoader.load(new File(FILE_PATH));
            int i = 1;
            List<OfferScenario> scenarios = scenarioFile.getScenarios();
            System.out.println("Loaded " + scenarios.size() + "scenarios...");
            for (OfferScenario scenario : scenarios) {
                long scenarioStart = System.nanoTime();

                System.out.println("\n========================================");
                System.out.println("🚀 STARTING SCENARIO " + i + "/" + scenarios.size());
                System.out.println("Scenario ID: " + scenario.getScenarioId());
                System.out.println("========================================");

                String impex = buildImpex(scenario);
                System.out.println(scenario.getScenarioId() + "\n-> Prepared Impex:\n" + impex);
                updateTheImpexViaHAC(page, impex, i);
                String productCode = scenario.getOffer().getProductCode();
                System.out.println("Solr Indexing for : " + productCode);
                runIndexingScriptViaHAC(page, buildIndexingGroovy(productCode));
                for(CollectionType channel : CollectionType.values()) {
                    openParticularPLPAndPIPPages(mopUserPage, productCode, i, "MOP", channel);
                    openParticularPLPAndPIPPages(staffUserPage, productCode, i, "STAFF", channel);
                }

                long scenarioEnd = System.nanoTime();
                long scenarioDuration = scenarioEnd - scenarioStart;

                System.out.println("✅ SCENARIO COMPLETED: " + scenario.getScenarioId());
                System.out.println("⏱️ Scenario Time: " + formatDuration(scenarioDuration));
                System.out.println("========================================\n");
                i++;
            }
        } catch (Exception e) {
            System.err.println("Something went wrong boss..." + e.getMessage());
        }
        long totalEnd = System.nanoTime();
        long totalDuration = totalEnd - totalStart;

        System.out.println("\n========================================");
        System.out.println("🏁 ALL SCENARIOS COMPLETED");
        System.out.println("⏱️ Total Execution Time: " + formatDuration(totalDuration));
        System.out.println("========================================");
    }

    private static void goToStorefrontAndWait(Page page) {

        page.navigate(EnvConfig.frontEnd(Environment.valueOf(ENV), "en").homePage());

        // 1️⃣ Wait for navigation to settle
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);

        // 2️⃣ Wait for search input to appear (NO JS eval)
        page.waitForSelector(
                SEARCH_BOX,
                new Page.WaitForSelectorOptions().setTimeout(15_000)
        );

        System.out.println("✅ Storefront loaded and search box ready");
    }

    public static void openParticularPLPAndPIPPages(Page page, String code, int scenarioCount, String staff, CollectionType channel){
        String traveller = CollectionType.HOMEDELIVERYTRAVELLER.equals(channel) || CollectionType.ARRIVAL.equals(channel) || CollectionType.DEPARTURE.equals(channel) ? "tr" : "nt";
        page.navigate(EnvConfig.plpURLs(Environment.valueOf(ENV), code, traveller, channel.toString()));
        page.waitForTimeout(3000);

        takeScreenshot(page, scenarioCount + "/" + staff + "_PLP_" + channel + ".png");
        // If already on PDP
        if (page.url().contains(PRODUCT_IN_URL)) {
            return;
        }

        // Otherwise click first product
        Locator firstResult = page.locator("a[href*='/product/']").first();
        firstResult.waitFor(new Locator.WaitForOptions().setTimeout(10_000));
        firstResult.click();

        if(CollectionType.ARRIVAL.equals(channel) || CollectionType.DEPARTURE.equals(channel) || CollectionType.HOMEDELIVERYTRAVELLER.equals(channel)){
            PDP.handleCollectionPoint(page, TravellerMode.TRAVELLER, channel);
        }else {
            PDP.handleCollectionPoint(page, TravellerMode.NON_TRAVELLER, channel);
        }
        page.waitForTimeout(3000);
        takeScreenshot(page, scenarioCount + "/" + staff + "_PDP_" + channel + ".png");
    }


    public static String buildImpex(OfferScenario scenario) {

        Offer offer = scenario.getOffer();
        String offerId = offer.getId();

        // 1️⃣ Reset relations

        return buildResetImpex(offerId) +

                // 2️⃣ Update offer core
                buildOfferUpdateImpex(offer) +

                // 3️⃣ Sub-models
                buildChannelPricingImpex(offerId, scenario.getChannels()) +
                buildUpcomingPriceImpex(offerId, scenario.getUpcomingPrices()) +
                buildDiscountRowImpex(offerId, scenario.getDiscounts());
    }

    private static String buildResetImpex(String offerId) {
        return """
                UPDATE Offer;id[unique=true];price;originPrice;discountPrice;discountStartDate;discountEndDate;discountCommittedStock;discountCommittedStockPriceID;discountUnitSold;availableDiscountCommittedStock;staffPrice;staffPriceStartDate;staffPriceEndDate;staffDiscountCommittedStock;staffDiscountCommittedStockPriceID;staffDiscountUnitSold;availableStaffDiscountCommittedStock;channelPricings;upcomingPrice;discountRows
                ;%s;;;;;;;;;;;;;;;;;;;
                """.formatted(offerId);
    }

    private static String buildOfferUpdateImpex(Offer offer) {

        List<String> headers = new ArrayList<>();
        List<String> values = new ArrayList<>();

        // ---------- REQUIRED ----------
        headers.add("id[unique=true]");
        values.add(offer.getId());

        // ---------- BASE PRICES ----------
        addIfPresent(headers, values, "price", offer.getPrice());
        addIfPresent(headers, values, "originPrice", offer.getOriginPrice());
        addIfPresent(headers, values, "totalPrice", offer.getTotalPrice());

        // ---------- DISCOUNT (CUSTOMER) ----------
        addIfPresent(headers, values, "discountPrice", offer.getDiscountPrice());
        addIfPresent(headers, values, "discountStartDate[dateformat = dd.MM.yyyy hh:mm:ss]", offer.getDiscountStartDate());
        addIfPresent(headers, values, "discountEndDate[dateformat = dd.MM.yyyy hh:mm:ss]", offer.getDiscountEndDate());
        addIfPresent(headers, values, "discountCommittedStock", offer.getDiscountCommittedStock());
        addIfPresent(headers, values, "discountCommittedStockPriceID", offer.getDiscountCommittedStockPriceID());
        addIfPresent(headers, values, "discountUnitSold", offer.getDiscountUnitSold());
        addIfPresent(headers, values, "availableDiscountCommittedStock", offer.getAvailableDiscountCommittedStock());

        // ---------- STAFF ----------
        addIfPresent(headers, values, "staffPrice", offer.getStaffPrice());
        addIfPresent(headers, values, "staffPriceStartDate[dateformat = dd.MM.yyyy hh:mm:ss]", offer.getStaffPriceStartDate());
        addIfPresent(headers, values, "staffPriceEndDate[dateformat = dd.MM.yyyy hh:mm:ss]", offer.getStaffPriceEndDate());
        addIfPresent(headers, values, "staffDiscountCommittedStock", offer.getStaffDiscountCommittedStock());
        addIfPresent(headers, values, "staffDiscountCommittedStockPriceID", offer.getStaffDiscountCommittedStockPriceID());
        addIfPresent(headers, values, "staffDiscountUnitSold", offer.getStaffDiscountUnitSold());
        addIfPresent(headers, values, "availableStaffDiscountCommittedStock", offer.getAvailableStaffDiscountCommittedStock());

        // ---------- GST ----------
        addIfPresent(headers, values, "gstAbsorbedTraveller", offer.getGstAbsorbedTraveller());
        addIfPresent(headers, values, "gstAbsorbedNonTraveller", offer.getGstAbsorbedNonTraveller());

        // ---------- DUTY ----------
        addIfPresent(headers, values, "dutyApplicable", offer.getDutyApplicable());
        addIfPresent(headers, values, "dutyAmount", offer.getDutyAmount());
        addIfPresent(headers, values, "dutyAbsorbedTraveller", offer.getDutyAbsorbedTraveller());
        addIfPresent(headers, values, "dutyAbsorbedNonTraveller", offer.getDutyAbsorbedNonTraveller());

        // ---------- STATE ----------
        addIfPresent(headers, values, "active", offer.getActive());

        // ---------- BUILD IMPEX ----------
        String headerLine = "UPDATE Offer;" + String.join(";", headers);
        String valueLine  = ";" + String.join(";", values);

        return headerLine + "\n" + valueLine + "\n\n";
    }

    private static void addIfPresent(
            List<String> headers,
            List<String> values,
            String header,
            Object value
    ) {
        if (value != null) {
            headers.add(header);
            values.add(value.toString());
        }
    }

    private static String buildChannelPricingImpex(
            String offerId,
            List<ChannelPricing> channels
    ) {

        if (channels == null || channels.isEmpty()) {
            return "";
        }

        // We build header dynamically ONCE
        List<String> headers = new ArrayList<>();
        headers.add("offer(id)[unique=true]");
        headers.add("channelCode[unique=true]");

        // Collect which optional fields are present in ANY row
        for (ChannelPricing cp : channels) {
            addHeaderIfPresent(headers, "price", cp.getPrice());
            addHeaderIfPresent(headers, "originPrice", cp.getOriginPrice());
            addHeaderIfPresent(headers, "discountPrice", cp.getDiscountPrice());
            addHeaderIfPresent(headers, "discountStartDate[dateformat = dd.MM.yyyy hh:mm:ss]", cp.getDiscountStartDate());
            addHeaderIfPresent(headers, "discountEndDate[dateformat = dd.MM.yyyy hh:mm:ss]", cp.getDiscountEndDate());
            addHeaderIfPresent(headers, "committedStock", cp.getCommittedStock());
            addHeaderIfPresent(headers, "priceID", cp.getPriceID());
            addHeaderIfPresent(headers, "unitSold", cp.getUnitSold());
            addHeaderIfPresent(headers, "availableCommittedStock", cp.getAvailableCommittedStock());
        }

        StringBuilder impex = new StringBuilder();
        impex.append("INSERT_UPDATE ChannelPricing;")
                .append(String.join(";", headers))
                .append("\n");

        // Build rows
        for (ChannelPricing cp : channels) {

            List<String> values = new ArrayList<>();

            for (String header : headers) {
                switch (header) {
                    case "offer(id)[unique=true]" -> values.add(offerId);
                    case "channelCode[unique=true]" -> values.add(cp.getChannelCode());

                    case "price" -> values.add(val(cp.getPrice()));
                    case "originPrice" -> values.add(val(cp.getOriginPrice()));
                    case "discountPrice" -> values.add(val(cp.getDiscountPrice()));
                    case "discountStartDate[dateformat = dd.MM.yyyy hh:mm:ss]" -> values.add(val(cp.getDiscountStartDate()));
                    case "discountEndDate[dateformat = dd.MM.yyyy hh:mm:ss]" -> values.add(val(cp.getDiscountEndDate()));
                    case "committedStock" -> values.add(val(cp.getCommittedStock()));
                    case "priceID" -> values.add(val(cp.getPriceID()));
                    case "unitSold" -> values.add(val(cp.getUnitSold()));
                    case "availableCommittedStock" -> values.add(val(cp.getAvailableCommittedStock()));

                    default -> values.add("");
                }
            }

            impex.append(";")
                    .append(String.join(";", values))
                    .append("\n");
        }

        return impex.append("\n").toString();
    }

    private static void addHeaderIfPresent(
            List<String> headers,
            String header,
            Object value
    ) {
        if (value != null && !headers.contains(header)) {
            headers.add(header);
        }
    }

    private static String buildUpcomingPriceImpex(
            String offerId,
            List<UpcomingPriceRow> upcomingPrices
    ) {

        if (upcomingPrices == null || upcomingPrices.isEmpty()) {
            return "";
        }

        // ---------- BUILD HEADER DYNAMICALLY ----------
        List<String> headers = new ArrayList<>();
        headers.add("offer(id)[unique=true]");
        headers.add("upcomingPriceID[unique=true]");

        for (UpcomingPriceRow row : upcomingPrices) {
            addHeaderIfPresent(headers, "channelCode", row.getChannelCode());
            addHeaderIfPresent(headers, "price", row.getPrice());
            addHeaderIfPresent(headers, "originPrice", row.getOriginPrice());
            addHeaderIfPresent(headers, "discountPrice", row.getDiscountPrice());
            addHeaderIfPresent(headers,
                    "startDate[dateformat = dd.MM.yyyy hh:mm:ss]",
                    row.getStartDate());
            addHeaderIfPresent(headers,
                    "endDate[dateformat = dd.MM.yyyy hh:mm:ss]",
                    row.getEndDate());
            addHeaderIfPresent(headers, "committedStock", row.getCommittedStock());
            addHeaderIfPresent(headers, "availableCommittedStock", row.getAvailableCommittedStock());
            addHeaderIfPresent(headers, "unitSold", row.getUnitSold());
        }

        StringBuilder impex = new StringBuilder();
        impex.append("INSERT_UPDATE UpcomingPriceRow;")
                .append(String.join(";", headers))
                .append("\n");

        // ---------- BUILD ROWS ----------
        for (UpcomingPriceRow row : upcomingPrices) {

            List<String> values = new ArrayList<>();

            for (String header : headers) {
                switch (header) {

                    case "offer(id)[unique=true]" ->
                            values.add(offerId);

                    case "upcomingPriceID[unique=true]" ->
                            values.add(row.getUpcomingPriceID());

                    case "channelCode" ->
                            values.add(val(row.getChannelCode()));

                    case "price" ->
                            values.add(val(row.getPrice()));

                    case "originPrice" ->
                            values.add(val(row.getOriginPrice()));

                    case "discountPrice" ->
                            values.add(val(row.getDiscountPrice()));

                    case "startDate[dateformat = dd.MM.yyyy hh:mm:ss]" ->
                            values.add(val(row.getStartDate()));

                    case "endDate[dateformat = dd.MM.yyyy hh:mm:ss]" ->
                            values.add(val(row.getEndDate()));

                    case "committedStock" ->
                            values.add(val(row.getCommittedStock()));

                    case "availableCommittedStock" ->
                            values.add(val(row.getAvailableCommittedStock()));

                    case "unitSold" ->
                            values.add(val(row.getUnitSold()));

                    default ->
                            values.add("");
                }
            }

            impex.append(";")
                    .append(String.join(";", values))
                    .append("\n");
        }

        return impex.append("\n").toString();
    }

    private static String buildDiscountRowImpex(
            String offerId,
            List<OfferDiscountRow> discountRows
    ) {

        if (discountRows == null || discountRows.isEmpty()) {
            return "";
        }

        // ---------- BUILD HEADER DYNAMICALLY ----------
        List<String> headers = new ArrayList<>();
        headers.add("offer(id)[unique=true]");
        headers.add("currency(isocode)[unique=true]");
        headers.add("discountType(code)[unique=true]");
        headers.add("staff[unique=true]");

        for (OfferDiscountRow row : discountRows) {
            addHeaderIfPresent(headers,
                    "startTime[dateformat = dd.MM.yyyy hh:mm:ss]",
                    row.getStartTime());
            addHeaderIfPresent(headers,
                    "endTime[dateformat = dd.MM.yyyy hh:mm:ss]",
                    row.getEndTime());
            addHeaderIfPresent(headers, "discountValue", row.getDiscountValue());
            addHeaderIfPresent(headers, "sellingPrice", row.getSellingPrice());
            addHeaderIfPresent(headers, "priceOverride", row.isPriceOverride());
        }

        StringBuilder impex = new StringBuilder();
        impex.append("INSERT_UPDATE OfferDiscountRow;")
                .append(String.join(";", headers))
                .append("\n");

        // ---------- BUILD ROWS ----------
        for (OfferDiscountRow row : discountRows) {

            List<String> values = new ArrayList<>();

            for (String header : headers) {
                switch (header) {

                    case "offer(id)[unique=true]" ->
                            values.add(offerId);

                    case "currency(isocode)[unique=true]" ->
                            values.add(val(row.getCurrencyIso()));

                    case "discountType(code)[unique=true]" ->
                            values.add(val(row.getDiscountType()));

                    case "staff[unique=true]" ->
                            values.add(String.valueOf(row.isStaff()));

                    case "startTime[dateformat = dd.MM.yyyy hh:mm:ss]" ->
                            values.add(val(row.getStartTime()));

                    case "endTime[dateformat = dd.MM.yyyy hh:mm:ss]" ->
                            values.add(val(row.getEndTime()));

                    case "discountValue" ->
                            values.add(val(row.getDiscountValue()));

                    case "sellingPrice" ->
                            values.add(val(row.getSellingPrice()));

                    case "priceOverride" ->
                            values.add(String.valueOf(row.isPriceOverride()));

                    default ->
                            values.add("");
                }
            }

            impex.append(";")
                    .append(String.join(";", values))
                    .append("\n");
        }

        return impex.append("\n").toString();
    }

    private static String val(Object o) {
        return o == null ? "" : o.toString();
    }

    public static void openHAC(Page page) {
        try {
            page.navigate(EnvConfig.hacUrl(Environment.valueOf(ENV)));

            page.getByPlaceholder("Username").fill("thallapelly.vinay");
            page.getByPlaceholder("Password").fill("thallapelly.vinay");

            page.getByRole(AriaRole.BUTTON,
                            new Page.GetByRoleOptions().setName("LOGIN"))
                    .click();

            page.waitForLoadState(LoadState.NETWORKIDLE);
        } catch (Exception e) {
            System.err.println("Boss something I'm not able to handle backoffice can you please handle manually...run");
            page.pause();
        }
    }

    public static void updateTheImpexViaHAC(Page page, String impex, int i) {

        page.navigate(EnvConfig.hacImportImpexUrl(Environment.valueOf(ENV)));

        // ---------- PASTE IMPEX ----------
        pasteImpex(page, impex);
        importImpex(page);

        System.out.println("✅ " + i + " Impex imported successfully...");
    }

    public static void runIndexingScriptViaHAC(Page page, String groovyScript) {
        try {
            // 1️⃣ Open scripting page
            page.navigate(EnvConfig.hacScriptingUrl(Environment.valueOf(ENV)));
            page.waitForLoadState(LoadState.NETWORKIDLE);

            // 2️⃣ Wait for CodeMirror editor
            page.waitForSelector(".CodeMirror");

            // Inject content directly
            page.evaluate(
                    "impex => {" +
                            "  const cmEl = document.querySelector('.CodeMirror');" +
                            "  if (!cmEl || !cmEl.CodeMirror) {" +
                            "    throw 'CodeMirror not initialized';" +
                            "  }" +
                            "  cmEl.CodeMirror.setValue(impex);" +
                            "  cmEl.CodeMirror.refresh();" +
                            "}", groovyScript
            );

            // 6️⃣ Click Execute button
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Execute"))
                    .click();
            page.waitForTimeout(7000);
            System.out.println("✅ Indexing script executed successfully");

        } catch (Exception e) {
            System.err.println("⚠️ Unable to execute indexing script in HAC");
            System.err.println(e.getMessage());

            // UI warning + pause
            page.evaluate("alert('Indexing script execution failed. Please check HAC manually')");
            page.pause();
        }
    }

    public static void importImpex(Page page) {

        page.getByRole(AriaRole.BUTTON,
                        new Page.GetByRoleOptions().setName("Import content"))
                .click();

        page.waitForTimeout(5000); // allow import to complete
    }


    public static void pasteImpex(Page page, String impex) {

        // Ensure Import content tab is active
        page.getByRole(AriaRole.TAB,
                        new Page.GetByRoleOptions().setName("Import content"))
                .click();

        // Wait for CodeMirror editor
        page.waitForSelector(".CodeMirror");

        // Inject content directly
        page.evaluate(
                "impex => {" +
                        "  const cmEl = document.querySelector('.CodeMirror');" +
                        "  if (!cmEl || !cmEl.CodeMirror) {" +
                        "    throw 'CodeMirror not initialized';" +
                        "  }" +
                        "  cmEl.CodeMirror.setValue(impex);" +
                        "  cmEl.CodeMirror.refresh();" +
                        "}", impex
        );
    }

    public static String buildIndexingGroovy(String productCode) {
        return """
import de.hybris.platform.core.model.product.ProductModel
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery
import de.hybris.platform.solrfacetsearch.enums.IndexerOperationValues
import de.hybris.platform.solrfacetsearch.config.FacetSearchConfig
import com.cag.core.utils.CagProductUtils

String productCode = "%s"

def fsq = new FlexibleSearchQuery(
        "SELECT {p.pk} FROM {Product AS p JOIN CatalogVersion AS cv ON {p.catalogVersion}={cv.pk}} " +
        "WHERE {p.code}=?code AND {cv.version}='Online'"
)
fsq.addQueryParameter("code", productCode)

def product = flexibleSearchService.search(fsq).result?.getAt(0)
assert product != null : "❌ Product not found: ${productCode}"

ProductModel baseProduct = CagProductUtils.getBaseProduct(product)
assert baseProduct != null : "❌ Base product not resolved"

FacetSearchConfig facetConfig =
        facetSearchConfigService.getConfiguration("cagIndex")
assert facetConfig != null : "❌ FacetSearchConfig cagIndex not found"

Map params = [:]
params.operation = IndexerOperationValues.UPDATE
params.items = [baseProduct]

indexerService.updateIndex(facetConfig, params)

println "✅ Solr index UPDATE triggered for base product: ${baseProduct.code}"
""".formatted(productCode);
    }

    private static void takeScreenshot(Page page, String fileName) {
        page.screenshot(new Page.ScreenshotOptions()
                .setPath(Paths.get("pricing-report/scenarios/" + fileName)));
        System.out.println("Screenshot taken for " + fileName);
    }

    private static String formatDuration(long nanos) {
        long seconds = nanos / 1_000_000_000;
        long minutes = seconds / 60;
        long remainingSeconds = seconds % 60;
        long millis = (nanos / 1_000_000) % 1000;

        if (minutes > 0) {
            return minutes + "m " + remainingSeconds + "s";
        }
        return remainingSeconds + "." + millis + "s";
    }

}