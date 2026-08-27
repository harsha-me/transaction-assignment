package com.example.transactionstarter.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

/**
 * Request body for creating a transaction.
 *
 * <p>{@code currency} and {@code transactionType} are deliberately kept as {@code String}
 * here rather than typed as their enum directly. If the field were the enum type, Jackson
 * would reject an unrecognised value while deserialising the JSON body, before Bean
 * Validation ever runs — that throws {@code HttpMessageNotReadableException} instead of
 * {@code MethodArgumentNotValidException}, giving a different, less consistent error shape
 * for what is really the same class of problem ("value not in the allowed set") as an
 * invalid amount or a blank field. Keeping them as {@code String} with a {@code @Pattern}
 * allow-list means every input problem flows through the same validation path and produces
 * the same field-level 400 response. The service converts {@code String -> enum} via
 * {@code valueOf(...)} only after validation has already guaranteed a legal value.
 *
 * <p>There is deliberately no {@code status} field: the initial status is always
 * server-assigned ({@code PENDING}), never client-supplied.
 */
public record CreateTransactionRequest(

        @NotBlank(message = "transactionId is required")
        @Pattern(regexp = "^[A-Za-z0-9_-]{1,64}$",
                message = "transactionId must be 1-64 characters: letters, digits, hyphens, or underscores")
        String transactionId,

        @NotBlank(message = "customerId is required")
        @Pattern(regexp = "^[A-Za-z0-9_-]{1,64}$",
                message = "customerId must be 1-64 characters: letters, digits, hyphens, or underscores")
        String customerId,

        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be greater than zero")
        @DecimalMax(value = MAX_AMOUNT, message = "amount must not exceed " + MAX_AMOUNT)
        @Digits(integer = 10, fraction = 2, message = "amount may have at most 2 decimal places")
        BigDecimal amount,

        @NotBlank(message = "currency is required")
        @Pattern(regexp = "USD|EUR|GBP|INR", message = "currency must be one of: USD, EUR, GBP, INR")
        String currency,

        @NotBlank(message = "transactionType is required")
        @Pattern(regexp = "PAYMENT|REFUND|TRANSFER|WITHDRAWAL|DEPOSIT",
                message = "transactionType must be one of: PAYMENT, REFUND, TRANSFER, WITHDRAWAL, DEPOSIT")
        String transactionType
) {
    /**
     * Maximum permitted transaction amount for this deployment.
     * Placeholder variant value — replace with the candidate's assigned maximum.
     * This is the single swap point: annotation attributes must be compile-time
     * constants, so this is where it has to live.
     */
    public static final String MAX_AMOUNT = "1000000.00";
}
