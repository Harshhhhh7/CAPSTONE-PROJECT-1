package com.capstone.api_sentinel.common.exception;

public class DuplicateApplicationNameException extends RuntimeException {

    public DuplicateApplicationNameException(String message) {
        super(message);
    }
}