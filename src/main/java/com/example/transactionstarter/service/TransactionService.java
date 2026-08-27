package com.example.transactionstarter.service;

import com.example.transactionstarter.dto.CreateTransactionRequest;
import com.example.transactionstarter.dto.TransactionResponse;
import com.example.transactionstarter.dto.UpdateTransactionStatusRequest;
import com.example.transactionstarter.entity.CurrencyCode;
import com.example.transactionstarter.entity.Transaction;
import com.example.transactionstarter.entity.TransactionStatus;
import com.example.transactionstarter.entity.TransactionType;
import com.example.transactionstarter.exception.DuplicateTransactionException;
import com.example.transactionstarter.exception.InvalidStatusTransitionException;
import com.example.transactionstarter.exception.TransactionNotFoundException;
import com.example.transactionstarter.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Owns every business rule for transactions: duplicate-ID rejection, status-transition
 * legality, and not-found handling. Controllers only translate HTTP <-> these methods.
 */
@Service
public class TransactionService {

    private final TransactionRepository repository;

    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    public TransactionResponse create(CreateTransactionRequest request) {
        if (repository.existsByTransactionId(request.transactionId())) {
            throw new DuplicateTransactionException(
                    "Transaction ID already exists: " + request.transactionId());
        }

        Instant now = Instant.now();
        Transaction transaction = new Transaction(
                request.transactionId(),
                request.customerId(),
                request.amount(),
                CurrencyCode.valueOf(request.currency()),
                TransactionType.valueOf(request.transactionType()),
                TransactionStatus.PENDING,
                now,
                now
        );

        Transaction saved = repository.save(transaction);
        return TransactionResponse.from(saved);
    }

    public TransactionResponse getByTransactionId(String transactionId) {
        return repository.findByTransactionId(transactionId)
                .map(TransactionResponse::from)
                .orElseThrow(() -> new TransactionNotFoundException(
                        "Transaction not found: " + transactionId));
    }

    public TransactionResponse updateStatus(String transactionId, UpdateTransactionStatusRequest request) {
        Transaction transaction = repository.findByTransactionId(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(
                        "Transaction not found: " + transactionId));

        TransactionStatus target = TransactionStatus.valueOf(request.status());
        TransactionStatus current = transaction.getStatus();

        if (!current.canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(
                    "Cannot transition transaction " + transactionId + " from " + current + " to " + target);
        }

        transaction.setStatus(target);
        transaction.setUpdatedAt(Instant.now());

        Transaction saved = repository.save(transaction);
        return TransactionResponse.from(saved);
    }

    /**
     * Returns an empty list, not a 404, when the customer has no transactions — 404 is
     * reserved for single-resource lookups (getByTransactionId); a collection endpoint
     * returning 200 with an empty body for "nothing found" is standard REST practice.
     */
    public List<TransactionResponse> getByCustomerId(String customerId) {
        return repository.findByCustomerId(customerId).stream()
                .map(TransactionResponse::from)
                .toList();
    }
}
