package com.lapx.regex;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataValidatorTest {

    @Test
    void validatesEmail() {
        assertTrue(DataValidator.isValidEmail("student@uwindsor.ca"));
        assertFalse(DataValidator.isValidEmail("not-an-email"));
    }

    @Test
    void validatesPrice() {
        assertTrue(DataValidator.isValidPrice("$1,299.99"));
        assertFalse(DataValidator.isValidPrice("12.999"));
    }
}
