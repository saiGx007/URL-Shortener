package com.sai.ganesh.model;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShortLinkValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsValidHttpsUrl() {
        ShortLink link = new ShortLink("https://example.com/path", "abc123");

        assertTrue(validator.validate(link).isEmpty());
    }

    @Test
    void rejectsHttpAndMalformedUrls() {
        ShortLink httpLink = new ShortLink("http://example.com/path", "abc123");
        ShortLink malformedLink = new ShortLink("https://", "def456");

        assertFalse(validator.validate(httpLink).isEmpty());
        assertFalse(validator.validate(malformedLink).isEmpty());
    }
}
