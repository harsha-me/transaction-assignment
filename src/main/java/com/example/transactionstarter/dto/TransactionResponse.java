package com.example.transactionstarter.dto;

import com.example.transactionstarter.entity.Transaction;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * API-facing view of a transaction. Deliberately excludes the internal surrogate primary
 * key ({@code Transaction.id}) — the public identifier is {@code transactionId}.
 */
public record TransactionResponse(
        String transactionId,
        String customerId,
        BigDecimal amount,
        String currency,
        String transactionType,
        String status,
        Instant createdAt,
        Instant updatedAt
) {

    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getCustomerId(),
                transaction.getAmount(),
                transaction.getCurrency().name(),
                transaction.getType().name(),
                transaction.getStatus().name(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt()
        );
    }
}
