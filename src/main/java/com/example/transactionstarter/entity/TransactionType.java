package com.example.transactionstarter.entity;

/**
 * Permitted transaction types for this deployment.
 *
 * <p>Placeholder variant values — replace with the exact set from the candidate's
 * assigned variant (invitation email) once known. This enum is the single place that
 * needs to change to swap the permitted set; every validation path (the
 * {@code @Pattern} allow-list on {@link com.example.transactionstarter.dto.CreateTransactionRequest}
 * and the {@code valueOf} conversion in the service) reads from it.
 */
public enum TransactionType {
    PAYMENT,
    REFUND,
    TRANSFER,
    WITHDRAWAL,
    DEPOSIT
}
