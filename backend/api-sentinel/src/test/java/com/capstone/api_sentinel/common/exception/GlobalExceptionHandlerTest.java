
package com.capstone.api_sentinel.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void shouldReturnNotFoundResponse() {

        ResourceNotFoundException exception =
                new ResourceNotFoundException("User not found with ID: 99");

        ResponseEntity<Map<String, Object>> response =
                handler.handleNotFound(exception);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().get("status"));
        assertEquals(
                "User not found with ID: 99",
                response.getBody().get("message")
        );
    }

    @Test
    void shouldReturnValidationErrorResponse() {

        Object target = new Object();

        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(target, "request");

        bindingResult.addError(
                new FieldError(
                        "request",
                        "name",
                        "Application name is required."
                )
        );

        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<Map<String, Object>> response =
                handler.handleValidationErrors(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().get("status"));
        assertEquals(
                "Validation failed",
                response.getBody().get("message")
        );

        @SuppressWarnings("unchecked")
        Map<String, String> fieldErrors =
                (Map<String, String>) response.getBody().get("fieldErrors");

        assertEquals(
                "Application name is required.",
                fieldErrors.get("name")
        );
    }

    @Test
    void shouldReturnBadRequestForIllegalArgumentException() {

        IllegalArgumentException exception =
                new IllegalArgumentException(
                        "Target resolves to a private or reserved IP address"
                );

        ResponseEntity<Map<String, Object>> response =
                handler.handleIllegalArgument(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().get("status"));
        assertEquals(
                "Bad Request",
                response.getBody().get("error")
        );
        assertEquals(
                "Target resolves to a private or reserved IP address",
                response.getBody().get("message")
        );
    }

}
