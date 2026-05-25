package org.automation.login;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class Login {

    private Login(){}

    public static void loginUser(Page page, String email, String password) {

        // 1️⃣ Hover My Account
        Locator myAccountIcon = page.locator("[data-selenium-id='myaccount-userLogin-button']");
        myAccountIcon.waitFor(new Locator.WaitForOptions().setTimeout(10000));
        myAccountIcon.hover();

        // 2️⃣ Click "Sign In / Register"
        Locator signInLink = page.locator("[data-test-id='loginAndRegistration']");

        signInLink.waitFor(new Locator.WaitForOptions().setTimeout(10000));
        signInLink.click();

        // 3️⃣ Wait for auth page (Gigya / OIDC)
        page.waitForURL(url -> url.contains("changiairport.com"), new Page.WaitForURLOptions().setTimeout(30000));

        // 4️⃣ Fill credentials
        page.getByLabel("Email address").fill(email);
        page.getByLabel("Password*").fill(password);

        // 5️⃣ Click Login (input submit)
        Locator loginBtn = page.locator("input[type='submit'][value='Login']");loginBtn.waitFor(new Locator.WaitForOptions().setTimeout(15000));
        loginBtn.click();

        // 6️⃣ wait for logged-in UI
        page.locator("[data-selenium-id='myaccount-userLogin-button']")
                .waitFor(new Locator.WaitForOptions().setTimeout(50000));

        System.out.println("✅ Login successful, user redirected back");
    }
}
