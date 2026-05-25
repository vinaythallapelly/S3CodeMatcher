package org.automation;

import org.apache.commons.lang3.StringUtils;
import org.automation.enums.Environment;

public class EnvConfig {

    private final String baseUrl;
    private final String locale;

    private EnvConfig(String baseUrl, String locale) {
        this.baseUrl = baseUrl;
        this.locale = locale;
    }

    public static EnvConfig frontEnd(Environment env, String locale) {
        return switch (env) {
            case UAT -> new EnvConfig(
                    "https://sb-aem-uat.ishopchangi.com",
                    locale
            );
            case UAT2 -> new EnvConfig(
                    "https://uat2.ishopchangi.com",
                    locale
            );
            case UAT3 -> new EnvConfig(
                    "https://uat3.ishopchangi.com",
                    locale
            );
            case SIT -> new EnvConfig(
                    "https://sb-aem-preprod.ishopchangi.com",
                    locale
            );
            case PROD -> new EnvConfig(
                    "https://www.ishopchangi.com",
                    locale
            );
        };
    }

    public static String backOfficeUrl(Environment env) {
        if(Environment.UAT.equals(env)){
            return "https://sb-commerce-uat.ishopchangi.com/cagsamlsso/saml/backoffice";
        }else if(Environment.SIT.equals(env)) {
            return "https://sb-commerce-dev.ishopchangi.com/cagsamlsso/saml/backoffice";
        }else {
            System.err.println("Boss wrong env you sent. Cross check from your end once...");
        }
        return StringUtils.EMPTY;
    }

    public static String hacUrl(Environment env) {
        if(Environment.UAT.equals(env)){
            return "https://sb-commerce-uat.ishopchangi.com/hac";
        }else if(Environment.SIT.equals(env)) {
            return "https://sb-commerce-dev.ishopchangi.com/hac";
        }else {
            System.err.println("Boss wrong env you sent. Cross check from your end once...");
        }
        return StringUtils.EMPTY;
    }

    public static String hacImportImpexUrl(Environment env) {
        if(Environment.UAT.equals(env)){
            return "https://sb-commerce-uat.ishopchangi.com/hac/console/impex/import";
        }else if(Environment.SIT.equals(env)) {
            return "https://sb-commerce-dev.ishopchangi.com/hac/console/impex/import";
        }else {
            System.err.println("Boss wrong env you sent. Cross check from your end once...");
        }
        return StringUtils.EMPTY;
    }

    public static String hacScriptingUrl(Environment env) {
        if(Environment.UAT.equals(env)){
            return "https://sb-commerce-uat.ishopchangi.com/hac/console/scripting";
        }else if(Environment.SIT.equals(env)) {
            return "https://sb-commerce-dev.ishopchangi.com/hac/console/scripting";
        }else {
            System.err.println("Boss wrong env you sent. Cross check from your end once...");
        }
        return StringUtils.EMPTY;
    }

    public static String plpURLs(Environment env, String productCode, String travelMode, String checkoutType) {

        String baseUrl;

        if (Environment.UAT.equals(env)) {
            baseUrl = "https://sb-aem-uat.ishopchangi.com/en/search?query=%s&cmode=%s&cagCollectionPoint=%s";
        } else if (Environment.SIT.equals(env)) {
            baseUrl = "https://sb-aem-preprod.ishopchangi.com/en/search?query=%s&cmode=%s&cagCollectionPoint=%s";
        } else {
            System.err.println("Boss wrong env you sent. Cross check from your end once...");
            return StringUtils.EMPTY;
        }

        return String.format(baseUrl, productCode, travelMode, checkoutType);
    }

    public String homePage() {
        return baseUrl + "/" + locale + "/home";
    }

    public String categoryPage(String categoryCode) {
        return baseUrl + "/" + locale + "/category/" + categoryCode;
    }

    public String cartPage() {
        return baseUrl + "/" + locale + "/checkout/cart";
    }

    public String checkoutPage() {
        return baseUrl + "/" + locale + "/checkout";
    }
}
