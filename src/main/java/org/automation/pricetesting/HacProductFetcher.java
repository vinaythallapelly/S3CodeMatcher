package org.automation.pricetesting;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.LoadState;
import org.automation.EnvConfig;
import org.automation.enums.Environment;

public class HacProductFetcher {

    public static void main(String[] args) {

        try (Playwright playwright = Playwright.create()) {

            Browser browser = playwright.chromium()
                    .launch(new BrowserType.LaunchOptions()
                            .setHeadless(false)); // set true for headless

            BrowserContext context = browser.newContext();
            Page page = context.newPage();

            PriceTesting.openHAC(page);

            String groovyScript = buildProductGroovyScript();

            page.pause();
            String json = executeGroovyAndGetJson(page, groovyScript);

            System.out.println("========== PRODUCTS JSON ==========");
            System.out.println(json);

            browser.close();
        }
    }

    // ---------------- EXECUTE GROOVY ----------------

    public static String executeGroovyAndGetJson(Page page, String groovyScript) {

        page.navigate(EnvConfig.hacScriptingUrl(Environment.valueOf("SIT")));
        page.waitForLoadState(LoadState.NETWORKIDLE);

        page.waitForSelector(".CodeMirror");

        // Inject script into CodeMirror
        page.evaluate("""
            script => {
              const cmEl = document.querySelector('.CodeMirror');
              if (!cmEl || !cmEl.CodeMirror) {
                throw 'CodeMirror not initialized';
              }
              cmEl.CodeMirror.setValue(script);
              cmEl.CodeMirror.refresh();
            }
        """, groovyScript);

        // Click Execute
        page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Execute"))
            .click();

        // Wait a bit for execution
        page.waitForTimeout(4000);

        // Click Output tab first
        page.click("#nav-tabs-output");

        // Wait for output <pre>
        page.waitForSelector("#output",
                new Page.WaitForSelectorOptions().setTimeout(20000));

        // Get JSON text
        String output = page.locator("#output").innerText();

        if (output == null || output.isBlank()) {
            throw new RuntimeException("HAC returned empty output");
        }

        return extractJson(output);
    }

    // ---------------- JSON EXTRACTION ----------------

    private static String extractJson(String text) {

        int startArray = text.indexOf("[");
        int startObject = text.indexOf("{");

        int start;

        if (startArray == -1 && startObject == -1) {
            throw new RuntimeException("No JSON found in output:\n" + text);
        }

        if (startArray == -1) {
            start = startObject;
        } else if (startObject == -1) {
            start = startArray;
        } else {
            start = Math.min(startArray, startObject);
        }

        return text.substring(start).trim();
    }

    // ---------------- GROOVY SCRIPT ----------------

    private static String buildProductGroovyScript() {

        return """
import groovy.json.JsonOutput
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery

def query = \"""
SELECT {p.pk}
FROM {Product AS p JOIN CatalogVersion AS cv ON {p.catalogVersion}={cv.pk}}
WHERE {cv.version}='Online'
AND {p.name} like '%apple%'
\"""

def fsq = new FlexibleSearchQuery(query)
def products = flexibleSearchService.search(fsq).result

def result = products.collect { p ->
    [
        code: p.code,
        name: p.name,
        catalogVersion: p.catalogVersion.version
    ]
}

println(JsonOutput.toJson(result))
""";
    }
}
