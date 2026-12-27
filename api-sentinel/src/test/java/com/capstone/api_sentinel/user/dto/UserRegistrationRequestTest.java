
package com.capstone.api_sentinel.user.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserRegistrationRequestTest {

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

        UserRegistrationRequest request =
                new UserRegistrationRequest(
                        "Rahul Sharma",
                        "rahul@example.com",
                        "StrongPassword123"
                );

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectBlankFullName() {

        UserRegistrationRequest request =
                new UserRegistrationRequest(
                        " ",
                        "rahul@example.com",
                        "StrongPassword123"
                );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectInvalidEmail() {

        UserRegistrationRequest request =
                new UserRegistrationRequest(
                        "Rahul Sharma",
                        "invalid-email",
                        "StrongPassword123"
                );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectShortPassword() {

        UserRegistrationRequest request =
                new UserRegistrationRequest(
                        "Rahul Sharma",
                        "rahul@example.com",
                        "123"
                );

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectBlankPassword() {

        UserRegistrationRequest request =
                new UserRegistrationRequest(
                        "Rahul Sharma",
                        "rahul@example.com",
                        " "
                );

        assertFalse(validator.validate(request).isEmpty());
    }
}
