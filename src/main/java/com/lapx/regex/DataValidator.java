package com.lapx.regex;

import java.util.regex.Pattern;

/**
 * MANDATORY FEATURE: Data validation using regular expressions.
 * Used for user input (email, password, search query) and for cleaning scraped data (price, URL).
 */
public final class DataValidator {

    private DataValidator() {}

    public static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    public static final Pattern PASSWORD = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,}$");
    public static final Pattern PRICE = Pattern.compile("^\\$?\\d{1,3}(,\\d{3})*(\\.\\d{1,2})?$");
    public static final Pattern URL = Pattern.compile("^https?://[\\w.-]+(:\\d+)?(/\\S*)?$");
    /** Letters, digits, spaces and a few symbols; blocks injection-ish input. */
    public static final Pattern SEARCH_QUERY = Pattern.compile("^[\\w\\s.\\-+\"]{1,100}$");

    public static boolean isValidEmail(String s)    { return s != null && EMAIL.matcher(s).matches(); }
    public static boolean isValidPassword(String s) { return s != null && PASSWORD.matcher(s).matches(); }
    public static boolean isValidPrice(String s)    { return s != null && PRICE.matcher(s).matches(); }
    public static boolean isValidUrl(String s)      { return s != null && URL.matcher(s).matches(); }
    public static boolean isValidQuery(String s)    { return s != null && SEARCH_QUERY.matcher(s).matches(); }
}
