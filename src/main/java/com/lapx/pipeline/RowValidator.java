package com.lapx.pipeline;

import com.lapx.regex.DataValidator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Matcher;

/**
 * MANDATORY FEATURE: Data validation using regular expressions - applied to every crawled row.
 * Cleans the values and either returns a {@link ValidRow} or the reason the row is rejected.
 */
public final class RowValidator {

    static final BigDecimal MIN_PRICE = new BigDecimal("50");
    static final BigDecimal MAX_PRICE = new BigDecimal("60000");

    private RowValidator() {}

    /**
     * @param title    cleaned title (listing noise removed)
     * @param titleRaw title exactly as crawled
     */
    public record ValidRow(String site, String productId, String category, String title, String titleRaw,
                           BigDecimal price, BigDecimal shipping, String url, LocalDate crawledAt) {}

    /** Either {@code row} or {@code rejectReason} is set. */
    public record Result(ValidRow row, String rejectReason) {
        static Result reject(String reason) { return new Result(null, reason); }
        public boolean valid() { return row != null; }
    }

    public static Result validate(RawRow raw) {
        // 1. URL: well-formed, one of the four retailers, and shaped like that retailer's product page
        String url = canonicalUrl(clean(raw.url()));
        if (url == null) return Result.reject("missing product URL");
        if (!DataValidator.isValidUrl(url)) return Result.reject("malformed product URL");
        String site = raw.site();
        if (!DataValidator.isValidSite(site)) return Result.reject("URL is not from one of the 4 retailers");
        if (!DataValidator.isValidProductUrl(site, url)) return Result.reject("URL is not a " + site + " product page");

        // 2. title (+ HomeGadgets: the real price is inside the title, "... from $1,860.95 ...")
        String titleRaw = clean(raw.title());
        if (titleRaw == null) return Result.reject("missing title");
        String titlePrice = find(DataValidator.TITLE_PRICE, titleRaw);
        String title = DataValidator.TITLE_NOISE.matcher(titleRaw.replace("''", "\"")).replaceFirst("").trim();
        if (!DataValidator.isValidTitle(title)) return Result.reject("invalid title");

        // 3. price. The HomeGadgets crawler wrote one price per page into the Price column, so the
        //    title's price is used for that site.
        String priceText = "HomeGadgets".equals(site) ? titlePrice : find(DataValidator.PRICE_IN_TEXT, clean(raw.price()));
        if (priceText == null && "HomeGadgets".equals(site)) return Result.reject("no price in HomeGadgets title");
        if (priceText == null) return Result.reject("missing price");
        if (!DataValidator.isValidPrice(priceText)) return Result.reject("invalid price");
        BigDecimal price = new BigDecimal(priceText.replace(",", ""));
        if (price.compareTo(MIN_PRICE) < 0 || price.compareTo(MAX_PRICE) > 0) return Result.reject("price out of range ($50-$60,000)");

        // 4. optional fields
        String productId = clean(raw.productId());
        if (productId != null && !DataValidator.isValidProductId(productId)) productId = null;

        return new Result(new ValidRow(site, productId, clean(raw.category()), title, titleRaw, price,
                shipping(clean(raw.shipping())), url, raw.crawledAt() == null ? LocalDate.now() : raw.crawledAt()), null);
    }

    /** "Free Shipping" -> 0, "$16.39 Shipping" -> 16.39, blank/unknown -> null. */
    static BigDecimal shipping(String text) {
        if (text == null) return null;
        if (DataValidator.FREE_SHIPPING.matcher(text).find()) return BigDecimal.ZERO;
        String p = find(DataValidator.PRICE_IN_TEXT, text);
        return p != null && DataValidator.isValidPrice(p) ? new BigDecimal(p.replace(",", "")) : null;
    }

    private static String find(java.util.regex.Pattern pattern, String text) {
        if (text == null) return null;
        Matcher m = pattern.matcher(text);
        return m.find() ? m.group(1) : null;
    }

    /** Drops ?query and #fragment so a product always has one URL. */
    static String canonicalUrl(String url) {
        return url == null ? null : url.replaceAll("[?#].*$", "");
    }

    static String clean(String s) {
        if (s == null) return null;
        String c = s.replace(' ', ' ').replaceAll("\\s+", " ").trim();
        return c.isEmpty() ? null : c;
    }
}
