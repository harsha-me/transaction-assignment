package com.example.transactionstarter.exception;

/** Thrown when a create request uses a transaction ID that already exists. */
public class DuplicateTransactionException extends RuntimeException {

    public DuplicateTransactionException(String message) {
        super(message);
    }
}
