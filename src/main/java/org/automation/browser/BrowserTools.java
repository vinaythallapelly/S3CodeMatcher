package org.automation.browser;

import com.microsoft.playwright.*;

import java.util.Map;

public class BrowserTools {

    private BrowserTools(){}

    public static Browser launchBrowser(Playwright playwright, boolean headless, int slowMo) {
        return playwright.chromium().launch(
                new BrowserType.LaunchOptions()
                        .setHeadless(headless)
                        .setSlowMo(slowMo)
        );
    }

    public static BrowserContext getBrowserContext(Browser browser, Map<String, String> cfg){
        return browser.newContext(
                new Browser.NewContextOptions()
                        .setViewportSize(1400, 1000)
                        .setHttpCredentials(cfg.get("basic.auth.user"), cfg.get("basic.auth.password"))
        );
    }

    public static Page getNewPage(BrowserContext context){
        Page page = context.newPage();
        page.setDefaultTimeout(15_000);
        page.setDefaultNavigationTimeout(30_000);
        return page;
    }
}
