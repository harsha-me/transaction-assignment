package com.example.transactionstarter.exception;

/** Thrown when a transaction is looked up by ID and no such transaction exists. */
public class TransactionNotFoundException extends RuntimeException {

    public TransactionNotFoundException(String message) {
        super(message);
    }
}
