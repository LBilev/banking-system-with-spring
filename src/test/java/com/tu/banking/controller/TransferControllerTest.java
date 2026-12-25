package com.tu.banking.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq; 
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tu.banking.dto.response.TransactionResponse;
import com.tu.banking.dto.response.TransferResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.model.Account;
import com.tu.banking.model.enums.TransactionType;
import com.tu.banking.service.TransactionService;

@WebMvcTest(TransferController.class)
class TransferControllerTest {

    private static final String TRANSFER = """
            { "fromAccountId": 10, "toAccountId": 20, "amount": 300.00, "description": "Rent" }
            """;
    private static final UUID KEY = UUID.fromString("123e4567-e89b-12d3-a456-426614174000"); 

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionService transactionService;

    @Test
    void aTransferReturns201WithBothSides() throws Exception {
        UUID reference = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.of(2026, 11, 24, 10, 0);
        when(transactionService.transfer(any(), eq(KEY))).thenReturn(new TransferResponse(reference, 
                new TransactionResponse(1L, reference, TransactionType.TRANSFER_OUT, new BigDecimal("300.00"),
                        new BigDecimal("400.00"), "Rent", now, 10L, null),
                new TransactionResponse(2L, reference, TransactionType.TRANSFER_IN, new BigDecimal("300.00"),
                        new BigDecimal("300.00"), "Rent", now, 20L, null)));

        mockMvc.perform(post("/api/transfers").header("Idempotency-Key", KEY).contentType(MediaType.APPLICATION_JSON).content(TRANSFER)) 
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value(reference.toString()))
                .andExpect(jsonPath("$.outgoing.accountId").value(10))
                .andExpect(jsonPath("$.incoming.accountId").value(20));
    }

    @Test
    void aTransferWithoutAccountsOrAmountIs400() throws Exception {
        mockMvc.perform(post("/api/transfers").header("Idempotency-Key", KEY).contentType(MediaType.APPLICATION_JSON).content("{}")) 
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fromAccountId").exists())
                .andExpect(jsonPath("$.errors.toAccountId").exists())
                .andExpect(jsonPath("$.errors.amount").value("Amount is required"));
        verifyNoInteractions(transactionService);
    }

    @Test
    void insufficientFundsIs422() throws Exception {
        when(transactionService.transfer(any(), eq(KEY))).thenThrow(new BusinessRuleException("Insufficient funds: the balance is 100.00")); 

        mockMvc.perform(post("/api/transfers").header("Idempotency-Key", KEY).contentType(MediaType.APPLICATION_JSON).content(TRANSFER)) 
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void aConcurrentChangeIs409() throws Exception {
        when(transactionService.transfer(any(), eq(KEY))).thenThrow(new ObjectOptimisticLockingFailureException(Account.class, 10L)); 

        mockMvc.perform(post("/api/transfers").header("Idempotency-Key", KEY).contentType(MediaType.APPLICATION_JSON).content(TRANSFER)) 
                .andExpect(status().isConflict());
    }

    @Test
    void malformedJsonIs400() throws Exception {
        mockMvc.perform(post("/api/transfers").header("Idempotency-Key", KEY).contentType(MediaType.APPLICATION_JSON).content("{ \"amount\": ")) 
                .andExpect(status().isBadRequest());
        verifyNoInteractions(transactionService);
    }

}
