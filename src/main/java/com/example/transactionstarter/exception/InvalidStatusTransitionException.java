package com.example.transactionstarter.exception;

/** Thrown when a status update requests a transition that is not allowed. */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
