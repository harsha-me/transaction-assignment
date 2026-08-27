package com.example.transactionstarter.controller;

import com.example.transactionstarter.dto.CreateTransactionRequest;
import com.example.transactionstarter.dto.TransactionResponse;
import com.example.transactionstarter.dto.UpdateTransactionStatusRequest;
import com.example.transactionstarter.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Thin HTTP mapping only — all business rules live in {@link TransactionService}.
 * Exceptions are not caught here; they propagate to the global exception handler.
 *
 * <p>The customer-transactions lookup is exposed here rather than on a separate
 * controller: there is no {@code Customer} entity in this exercise, so nesting it under
 * {@code /api/customers/{customerId}/transactions} is a URL-shape choice, not a sign of a
 * missing resource.
 */
@RestController
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @PostMapping("/api/transactions")
    public ResponseEntity<TransactionResponse> createTransaction(@Valid @RequestBody CreateTransactionRequest request) {
        TransactionResponse response = service.create(request);
        return ResponseEntity.created(URI.create("/api/transactions/" + response.transactionId())).body(response);
    }

    @GetMapping("/api/transactions/{transactionId}")
    public ResponseEntity<TransactionResponse> getTransaction(@PathVariable String transactionId) {
        return ResponseEntity.ok(service.getByTransactionId(transactionId));
    }

    @PatchMapping("/api/transactions/{transactionId}/status")
    public ResponseEntity<TransactionResponse> updateStatus(@PathVariable String transactionId,
                                                             @Valid @RequestBody UpdateTransactionStatusRequest request) {
        return ResponseEntity.ok(service.updateStatus(transactionId, request));
    }

    @GetMapping("/api/customers/{customerId}/transactions")
    public ResponseEntity<List<TransactionResponse>> getCustomerTransactions(@PathVariable String customerId) {
        return ResponseEntity.ok(service.getByCustomerId(customerId));
    }
}
