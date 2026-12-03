package com.lapx.crawler.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lapx.crawler.SpecExtractor;
import com.lapx.entity.Laptop;
import com.lapx.regex.DataValidator;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared product-page parsing. Most retailers embed schema.org Product data as JSON-LD
 * (&lt;script type="application/ld+json"&gt;), which is far more stable than CSS classes, so that is read
 * first; meta tags and an &lt;h1&gt; are fallbacks. Specs are then pulled from the title with regex
 * ({@link SpecExtractor}).
 */
public abstract class AbstractSiteParser implements SiteParser {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Pattern NUMBER = Pattern.compile("\\d[\\d,]*(?:\\.\\d+)?");

    protected abstract String domain();

    /** Retailer's own product id taken from the URL (stored in source_product_id). */
    protected abstract String productIdFromUrl(String url);

    @Override
    public Optional<Laptop> parseProduct(String url, Document doc) {
        String canonical = canonicalUrl(url);
        JsonNode product = findJsonLdProduct(doc);

        String title = product != null ? text(product.get("name")) : null;
        if (title == null) title = meta(doc, "meta[property=og:title]");
        if (title == null) {
            Element h1 = doc.selectFirst("h1");
            title = h1 == null ? null : h1.text();
        }
        if (title == null || title.isBlank()) return Optional.empty();
        title = Parser.unescapeEntities(title, false).replaceAll("\\s+", " ").trim();

        BigDecimal price = product != null ? priceFromOffers(product.get("offers")) : null;
        if (price == null) price = parsePrice(meta(doc, "meta[itemprop=price]"));
        if (price == null) price = parsePrice(meta(doc, "meta[property=product:price:amount]"));
        if (price == null) price = priceFallback(doc);
        if (price == null || price.signum() <= 0) return Optional.empty();

        Laptop laptop = Laptop.builder()
                .sourceSite(siteName())
                .sourceDomain(domain())
                .sourceProductId(productIdFromUrl(canonical))
                .title(title)
                .priceCad(price)
                .productUrl(canonical)
                .scrapedDate(LocalDate.now())
                .build();

        if (product != null) {
            JsonNode brand = product.get("brand");
            String brandName = brand == null ? null : brand.isObject() ? text(brand.get("name")) : text(brand);
            if (brandName != null) laptop.setBrand(normaliseBrand(brandName));
            String model = text(product.get("mpn"));
            if (model != null) laptop.setModel(model);
            laptop.setCondition(condition(product.get("offers")));
        }

        String description = product != null ? text(product.get("description")) : meta(doc, "meta[name=description]");
        SpecExtractor.enrich(laptop, title + (description == null ? "" : " " + description));
        return SpecExtractor.looksLikeLaptop(laptop) ? Optional.of(laptop) : Optional.empty();
    }

    /** Site-specific price selector, used only when no structured price exists. */
    protected BigDecimal priceFallback(Document doc) {
        return null;
    }

    /** Drops ?query and #fragment so the same product always has the same URL. */
    protected String canonicalUrl(String url) {
        int cut = url.length();
        for (char c : new char[]{'?', '#'}) {
            int i = url.indexOf(c);
            if (i >= 0) cut = Math.min(cut, i);
        }
        return url.substring(0, cut);
    }

    protected static String lastPathSegment(String url) {
        String path = URI.create(url).getPath();
        String[] parts = path.split("/");
        return parts.length == 0 ? null : parts[parts.length - 1];
    }

    protected static String firstGroup(Pattern p, String s) {
        Matcher m = p.matcher(s);
        return m.find() ? m.group(1) : null;
    }

    // ---------- JSON-LD helpers ----------

    private JsonNode findJsonLdProduct(Document doc) {
        for (Element script : doc.select("script[type=application/ld+json]")) {
            try {
                JsonNode root = JSON.readTree(script.data());
                for (JsonNode node : flatten(root)) {
                    if (isType(node, "Product")) return node;
                }
            } catch (Exception ignored) {
                // malformed JSON-LD on the page; try the next block
            }
        }
        return null;
    }

    private static List<JsonNode> flatten(JsonNode root) {
        List<JsonNode> out = new ArrayList<>();
        if (root == null) return out;
        if (root.isArray()) root.forEach(n -> out.addAll(flatten(n)));
        else if (root.isObject()) {
            out.add(root);
            if (root.has("@graph")) out.addAll(flatten(root.get("@graph")));
        }
        return out;
    }

    private static boolean isType(JsonNode node, String type) {
        JsonNode t = node.get("@type");
        if (t == null) return false;
        if (t.isArray()) {
            for (JsonNode x : t) if (type.equalsIgnoreCase(x.asText())) return true;
            return false;
        }
        return type.equalsIgnoreCase(t.asText());
    }

    /** Offer.price, AggregateOffer.lowPrice, or the lowest price in an array of offers. */
    private static BigDecimal priceFromOffers(JsonNode offers) {
        if (offers == null) return null;
        if (offers.isArray()) {
            BigDecimal min = null;
            for (JsonNode o : offers) {
                BigDecimal p = priceFromOffers(o);
                if (p != null && (min == null || p.compareTo(min) < 0)) min = p;
            }
            return min;
        }
        BigDecimal p = parsePrice(text(offers.get("price")));
        if (p == null) p = parsePrice(text(offers.get("lowPrice")));
        if (p == null && offers.has("offers")) p = priceFromOffers(offers.get("offers"));
        return p;
    }

    private static String condition(JsonNode offers) {
        if (offers == null) return null;
        JsonNode o = offers.isArray() && !offers.isEmpty() ? offers.get(0) : offers;
        String c = text(o.get("itemCondition"));
        if (c == null) return null;
        c = c.toLowerCase(Locale.ROOT);
        if (c.contains("refurbished")) return "Refurbished";
        if (c.contains("used") || c.contains("damaged")) return "Open Box";
        return "New";
    }

    /** "$1,299.99" / "1299.99" / 1299.99 -> 1299.99 (validated with the PRICE regex). */
    static BigDecimal parsePrice(String raw) {
        if (raw == null) return null;
        Matcher m = NUMBER.matcher(raw);
        if (!m.find()) return null;
        String n = m.group();
        if (!n.contains(",") && !DataValidator.isValidPrice(n) && !n.matches("\\d+(\\.\\d{1,2})?")) return null;
        try {
            return new BigDecimal(n.replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String text(JsonNode n) {
        if (n == null || n.isNull()) return null;
        String s = n.isValueNode() ? n.asText() : null;
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String meta(Document doc, String selector) {
        Element e = doc.selectFirst(selector);
        if (e == null) return null;
        String c = e.attr("content");
        return c.isBlank() ? null : c.trim();
    }

    private static String normaliseBrand(String b) {
        for (String known : SpecExtractor.BRANDS) if (known.equalsIgnoreCase(b.trim())) return known;
        return b.trim();
    }
}
