package com.example.transactionstarter.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests through the real Spring context and an in-memory H2 database.
 * {@code @Transactional} rolls back each test's writes automatically, so tests don't need
 * to coordinate unique transaction IDs across the whole class.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private String createBody(String transactionId, String customerId, String amount,
                               String currency, String type) {
        return """
                {"transactionId":"%s","customerId":"%s","amount":%s,"currency":"%s","transactionType":"%s"}
                """.formatted(transactionId, customerId, amount, currency, type);
    }

    @Test
    void createTransaction_returns201AndLocationAndBody_whenValid() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-1", "CUST-1", "100.00", "USD", "PAYMENT")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/transactions/TX-1"))
                .andExpect(jsonPath("$.transactionId").value("TX-1"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createTransaction_returns400_whenValidationFails() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-2", "CUST-1", "-5", "XYZ", "PAYMENT")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    void createTransaction_returns409_whenTransactionIdAlreadyExists() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-3", "CUST-1", "100.00", "USD", "PAYMENT")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-3", "CUST-1", "50.00", "USD", "PAYMENT")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getTransaction_returns404_whenNotFound() throws Exception {
        mockMvc.perform(get("/api/transactions/DOES-NOT-EXIST"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getTransaction_returns200AndBody_whenExists() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-4", "CUST-2", "75.25", "EUR", "REFUND")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/transactions/TX-4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value("TX-4"))
                .andExpect(jsonPath("$.currency").value("EUR"));
    }

    @Test
    void updateStatus_returns200_whenPendingToCompleted() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-5", "CUST-3", "10.00", "GBP", "DEPOSIT")))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/transactions/TX-5/status")
                        .contentType("application/json")
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void updateStatus_returns409_whenCompletedToFailed() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-6", "CUST-3", "10.00", "GBP", "WITHDRAWAL")))
                .andExpect(status().isCreated());
        mockMvc.perform(patch("/api/transactions/TX-6/status")
                        .contentType("application/json")
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/transactions/TX-6/status")
                        .contentType("application/json")
                        .content("{\"status\":\"FAILED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void getCustomerTransactions_returnsOnlyMatchingTransactions() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-7", "CUST-7", "10.00", "USD", "PAYMENT")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-8", "CUST-7", "20.00", "USD", "PAYMENT")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/transactions")
                        .contentType("application/json")
                        .content(createBody("TX-9", "CUST-OTHER", "30.00", "USD", "PAYMENT")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/customers/CUST-7/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/customers/NOBODY/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
