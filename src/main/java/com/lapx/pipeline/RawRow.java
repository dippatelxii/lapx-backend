package com.lapx.pipeline;

import java.time.LocalDate;

/**
 * One row of a crawler's CSV, mapped to common fields (values still raw / uncleaned).
 * @param site      retailer, worked out from the product URL's domain (null if unknown)
 * @param crawledAt date taken from the file name (e.g. Newegg_Laptops_2026-11-25_...csv) or the file's date
 */
public record RawRow(String sourceFile, long line, String site, String productId, String category,
                     String title, String price, String shipping, String url, LocalDate crawledAt) {}
