
package com.capstone.api_sentinel.application.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationRegistrationRequestTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldAcceptValidRegistrationRequest() {

        ApplicationRegistrationRequest request =
                new ApplicationRegistrationRequest(
                        "ShopEasy",
                        "https://example.com",
                        "E-commerce application",
                        true
                );

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectBlankApplicationName() {

        ApplicationRegistrationRequest request =
                new ApplicationRegistrationRequest(
                        " ",
                        "https://example.com",
                        "Test application",
                        true
                );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectMissingBaseUrl() {

        ApplicationRegistrationRequest request =
                new ApplicationRegistrationRequest(
                        "ShopEasy",
                        " ",
                        "Test application",
                        true
                );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectUnconfirmedAuthorization() {

        ApplicationRegistrationRequest request =
                new ApplicationRegistrationRequest(
                        "ShopEasy",
                        "https://example.com",
                        "Test application",
                        false
                );

        assertFalse(validator.validate(request).isEmpty());
    }
    @Test
    void shouldRejectInvalidUrl() {

        ApplicationRegistrationRequest request =
                new ApplicationRegistrationRequest(
                        "ShopEasy",
                        "not-a-valid-url",
                        "Test application",
                        true
                );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectUnsupportedUrlScheme() {

        ApplicationRegistrationRequest request =
                new ApplicationRegistrationRequest(
                        "ShopEasy",
                        "ftp://example.com",
                        "Test application",
                        true
                );

        assertFalse(validator.validate(request).isEmpty());
    }
}
