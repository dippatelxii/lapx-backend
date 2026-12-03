package com.lapx.engine;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TokenizerTest {

    @Test
    void keepsModelNumbersAndScreenSizes() {
        assertEquals(List.of("asus", "vivobook", "15.6", "i5-13420h", "16gb"),
                Tokenizer.tokenize("ASUS Vivobook 15.6\" i5-13420H, 16GB"));
    }
}
