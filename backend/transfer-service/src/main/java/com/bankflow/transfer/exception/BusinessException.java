package com.bankflow.transfer.exception;

import org.springframework.http.HttpStatus;

/**
 * An expected business rejection (insufficient funds, unknown account, ...).
 * Deliberately excluded from circuit breaker metrics and retries: a business
 * "no" is not an infrastructure failure.
 */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
