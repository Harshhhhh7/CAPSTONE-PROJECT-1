package com.capstone.api_sentinel.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

public class HttpUrlValidator
        implements ConstraintValidator<ValidHttpUrl, String> {

    @Override
    public boolean isValid(
            String value,
            ConstraintValidatorContext context) {

        // Blank values are handled separately by @NotBlank.
        if (value == null || value.isBlank()) {
            return true;
        }

        try {
            URI uri = new URI(value.trim());

            String scheme = uri.getScheme();

            if (scheme == null) {
                return false;
            }

            scheme = scheme.toLowerCase(Locale.ROOT);

            // Only HTTP and HTTPS are supported.
            if (!scheme.equals("http") && !scheme.equals("https")) {
                return false;
            }

            // A valid host is required.
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                return false;
            }

            // Do not accept embedded usernames or passwords.
            if (uri.getRawUserInfo() != null) {
                return false;
            }

            // Reject invalid port numbers.
            if (uri.getPort() > 65535) {
                return false;
            }

            // Base URLs must not contain a query or fragment.
            if (uri.getRawQuery() != null
                    || uri.getRawFragment() != null) {
                return false;
            }

            return true;

        } catch (URISyntaxException exception) {
            return false;
        }
    }
}