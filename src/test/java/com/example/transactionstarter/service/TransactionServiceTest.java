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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository repository;

    @InjectMocks
    private TransactionService service;

    private Transaction pendingTransaction() {
        return new Transaction("TX-1", "CUST-1", new BigDecimal("100.00"),
                CurrencyCode.USD, TransactionType.PAYMENT, TransactionStatus.PENDING,
                Instant.now(), Instant.now());
    }

    @Test
    void create_savesAndReturnsTransaction_whenValid() {
        CreateTransactionRequest request = new CreateTransactionRequest(
                "TX-1", "CUST-1", new BigDecimal("100.00"), "USD", "PAYMENT");
        when(repository.existsByTransactionId("TX-1")).thenReturn(false);
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response = service.create(request);

        assertThat(response.transactionId()).isEqualTo("TX-1");
        assertThat(response.customerId()).isEqualTo("CUST-1");
        assertThat(response.status()).isEqualTo("PENDING");
        assertThat(response.currency()).isEqualTo("USD");
        assertThat(response.transactionType()).isEqualTo("PAYMENT");
        verify(repository, times(1)).save(any(Transaction.class));
    }

    @Test
    void create_throwsDuplicateTransactionException_whenTransactionIdAlreadyExists() {
        CreateTransactionRequest request = new CreateTransactionRequest(
                "TX-1", "CUST-1", new BigDecimal("100.00"), "USD", "PAYMENT");
        when(repository.existsByTransactionId("TX-1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(DuplicateTransactionException.class)
                .hasMessageContaining("TX-1");
    }

    @Test
    void getByTransactionId_throwsNotFoundException_whenMissing() {
        when(repository.findByTransactionId("MISSING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByTransactionId("MISSING"))
                .isInstanceOf(TransactionNotFoundException.class)
                .hasMessageContaining("MISSING");
    }

    @Test
    void updateStatus_allowsPendingToCompleted() {
        Transaction transaction = pendingTransaction();
        when(repository.findByTransactionId("TX-1")).thenReturn(Optional.of(transaction));
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response = service.updateStatus("TX-1", new UpdateTransactionStatusRequest("COMPLETED"));

        assertThat(response.status()).isEqualTo("COMPLETED");
    }

    @Test
    void updateStatus_rejectsCompletedToFailed() {
        Transaction transaction = pendingTransaction();
        transaction.setStatus(TransactionStatus.COMPLETED);
        when(repository.findByTransactionId("TX-1")).thenReturn(Optional.of(transaction));

        assertThatThrownBy(() -> service.updateStatus("TX-1", new UpdateTransactionStatusRequest("FAILED")))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void updateStatus_throwsNotFoundException_whenTransactionMissing() {
        when(repository.findByTransactionId("MISSING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateStatus("MISSING", new UpdateTransactionStatusRequest("COMPLETED")))
                .isInstanceOf(TransactionNotFoundException.class);
    }

    @Test
    void getByCustomerId_returnsEmptyList_whenNoneFound() {
        when(repository.findByCustomerId("NO-SUCH-CUSTOMER")).thenReturn(List.of());

        List<TransactionResponse> responses = service.getByCustomerId("NO-SUCH-CUSTOMER");

        assertThat(responses).isEmpty();
    }
}
