package com.lapx.pipeline;

/**
 * Columns of the merged CSV - the same names as data/lapx_laptops_merged.csv, so the startup loader and the
 * DB script read both files the same way.
 */
public final class MergedCsvFormat {

    private MergedCsvFormat() {}

    public static final String[] HEADERS = {
            "lapx_id", "source_site", "source_domain", "source_product_id", "source_category",
            "title", "title_raw", "brand", "series", "condition", "segment",
            "price_cad", "shipping_cad", "total_price_cad",
            "cpu_brand", "cpu_family", "cpu_model", "cpu_tier", "gpu_model", "gpu_type",
            "ram_gb", "storage_gb", "storage_type", "screen_in", "resolution", "touchscreen", "os",
            "product_url", "scraped_date", "match_key", "group_id",
            "group_offer_count", "group_site_count", "group_min_price_cad", "is_lowest_in_group", "search_text"};
}
