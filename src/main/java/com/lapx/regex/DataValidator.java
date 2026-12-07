package com.lapx.regex;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * MANDATORY FEATURE: Data validation using regular expressions.
 * Used for user input (email, password, search query) and for every row of a crawl CSV before it is stored.
 */
public final class DataValidator {

    private DataValidator() {}

    // ---------- user input ----------
    public static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    public static final Pattern PASSWORD = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,}$");
    /** Letters, digits, spaces and a few symbols; blocks injection-ish input. */
    public static final Pattern SEARCH_QUERY = Pattern.compile("^[\\w\\s.\\-+\"]{1,100}$");

    // ---------- scraped data ----------
    /** "$1,299.99", "1299.99", "849" - optional $, optional thousands separators, max 2 decimals. */
    public static final Pattern PRICE = Pattern.compile("^\\$?(?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d{1,2})?$");
    /** Finds a price inside noisy text such as "$1,299.99 (3 Offers)" or "Now: $849.00". */
    public static final Pattern PRICE_IN_TEXT = Pattern.compile("\\$?\\s?((?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d{1,2})?)");
    public static final Pattern URL = Pattern.compile("^https?://[\\w.-]+(:\\d+)?(/\\S*)?$");
    /**
     * 10-1000 visible characters, contains a letter, no control characters and no unfilled template
     * placeholders such as "{Product Condition Short}".
     */
    public static final Pattern TITLE = Pattern.compile("^(?=.*\\p{L})(?!.*\\{[^}]*\\})[^\\p{Cntrl}]{10,1000}$");
    /** Price shown inside a listing title: "... Laptop from $1,860.95 Compare 6 retailers" (HomeGadgets). */
    public static final Pattern TITLE_PRICE = Pattern.compile("(?i)\\bfrom\\s+\\$\\s?((?:\\d{1,3}(?:,\\d{3})+|\\d+)(?:\\.\\d{1,2})?)");
    /** Host of a URL: "https://www.newegg.ca/p/..." -> "newegg.ca" (group 1). */
    public static final Pattern URL_HOST = Pattern.compile("^https?://(?:www\\.)?([a-z0-9.-]+)", Pattern.CASE_INSENSITIVE);
    /** Which retailer a product URL belongs to. */
    public static final Map<String, String> SITE_BY_DOMAIN = Map.of(
            "canadacomputers.com", "Canada Computers", "newegg.ca", "Newegg",
            "pc-canada.com", "PC Canada", "homegadgets.ca", "HomeGadgets");

    /** Listing-card text that some crawlers pick up after the title: "... from $787.99 1 offer ↑ Price rising". */
    public static final Pattern TITLE_NOISE = Pattern.compile("(?i)\\s+(?:laptop\\s+)?from\\s+\\$\\s?[\\d,]+(?:\\.\\d{2})?\\b.*$");
    public static final Pattern PRODUCT_ID = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9/_.\\-]{0,63}$");
    public static final Pattern SITE = Pattern.compile("^(Canada Computers|Newegg|PC Canada|HomeGadgets)$");
    /** "Free Shipping", "FREE", "$4.99 Shipping" */
    public static final Pattern FREE_SHIPPING = Pattern.compile("(?i)\\bfree\\b");
    public static final Pattern ISO_DATE = Pattern.compile("^(\\d{4}-\\d{2}-\\d{2})(?:T\\d{2}:\\d{2}(?::\\d{2})?)?$");

    /** Product-page URL shape per retailer - rejects category pages, carts, other domains. */
    public static final Map<String, Pattern> PRODUCT_URL_BY_SITE = Map.of(
            "Canada Computers", Pattern.compile("^https://www\\.canadacomputers\\.com/en/[a-z0-9-]+/\\d+/[^/?#\\s]+\\.html$"),
            "Newegg", Pattern.compile("^https://www\\.newegg\\.ca/(?:[^/?#\\s]+/)?p/[A-Za-z0-9-]+$"),
            "PC Canada", Pattern.compile("^https://www\\.pc-canada\\.com/item/[^?#\\s]+$"),
            "HomeGadgets", Pattern.compile("^https://www\\.homegadgets\\.ca/laptops?/[a-z0-9][a-z0-9-]*$"));

    public static boolean isValidEmail(String s)    { return s != null && EMAIL.matcher(s).matches(); }
    public static boolean isValidPassword(String s) { return s != null && PASSWORD.matcher(s).matches(); }
    public static boolean isValidPrice(String s)    { return s != null && PRICE.matcher(s.trim()).matches(); }
    public static boolean isValidUrl(String s)      { return s != null && URL.matcher(s).matches(); }
    public static boolean isValidQuery(String s)    { return s != null && SEARCH_QUERY.matcher(s).matches(); }
    public static boolean isValidTitle(String s)    { return s != null && TITLE.matcher(s).matches(); }
    public static boolean isValidSite(String s)     { return s != null && SITE.matcher(s).matches(); }
    public static boolean isValidProductId(String s) { return s != null && PRODUCT_ID.matcher(s).matches(); }

    /** Retailer name for a URL, or null when the domain is not one of the four retailers. */
    public static String siteOf(String url) {
        if (url == null) return null;
        java.util.regex.Matcher m = URL_HOST.matcher(url.trim());
        return m.find() ? SITE_BY_DOMAIN.get(m.group(1).toLowerCase(java.util.Locale.ROOT)) : null;
    }

    public static boolean isValidProductUrl(String site, String url) {
        Pattern p = PRODUCT_URL_BY_SITE.get(site);
        return p != null && url != null && p.matcher(url).matches();
    }
}
