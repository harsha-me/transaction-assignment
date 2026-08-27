package com.example.transactionstarter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request body for updating a transaction's status.
 *
 * <p>{@code status} is kept as a {@code String} with a {@code @Pattern} allow-list for the
 * same reason as {@link CreateTransactionRequest}'s {@code currency}/{@code transactionType}
 * fields: an unrecognised literal and a recognised-but-illegal-transition both need to be
 * reported cleanly, and only the former can be caught by Bean Validation alone (the latter
 * depends on the transaction's current stored state, so it's checked in the service).
 */
public record UpdateTransactionStatusRequest(

        @NotBlank(message = "status is required")
        @Pattern(regexp = "PENDING|COMPLETED|FAILED", message = "status must be one of: PENDING, COMPLETED, FAILED")
        String status
) {
}
