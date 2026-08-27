package com.example.transactionstarter.entity;

/**
 * Lifecycle states for a {@link Transaction}.
 *
 * <p>{@code PENDING} is the only non-terminal status, assigned automatically when a
 * transaction is created. {@code COMPLETED} and {@code FAILED} are strictly terminal:
 * once a transaction has completed or failed, nothing about its status may change again,
 * not even re-setting the same value. A correction to a completed transaction (e.g. a
 * refund) is modelled as a brand new transaction with its own transaction ID, not a
 * mutation of the original record, so the transaction history stays an immutable audit
 * trail. A failed transaction that needs retrying is resubmitted under a new transaction
 * ID rather than resurrected in place.
 */
public enum TransactionStatus {
    PENDING,
    COMPLETED,
    FAILED;

    /**
     * Returns whether moving from this status to {@code target} is an allowed transition.
     */
    public boolean canTransitionTo(TransactionStatus target) {
        return this == PENDING && (target == COMPLETED || target == FAILED);
    }
}
