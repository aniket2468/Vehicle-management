package com.example.vehicles.billing;

/**
 * Thrown when payment data breaks a business rule.
 *
 * <p>It extends {@link RuntimeException}, so it is <b>unchecked</b>: callers are not forced to catch it.
 * Use unchecked exceptions for invalid input and programming errors. Use checked ones (extends {@code Exception})
 * only when the caller can realistically recover, e.g. a file that may not exist. Modern Java/Spring code is mostly unchecked.
 */
public class InvalidPaymentException extends RuntimeException {

    public InvalidPaymentException(String message) {
        super(message);
    }
}
