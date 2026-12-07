package com.tu.banking.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tu.banking.dto.response.AccountResponse;
import com.tu.banking.dto.response.HolderSummary;
import com.tu.banking.dto.response.StatementResponse;
import com.tu.banking.dto.response.TransactionResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.model.enums.AccountType;
import com.tu.banking.model.enums.TransactionType;
import com.tu.banking.service.AccountService;
import com.tu.banking.service.TransactionService;

@WebMvcTest(AccountController.class)
class AccountControllerTest {

    private static final AccountResponse JOINT_ACCOUNT = new AccountResponse(10L, "BG18TUBK00011000000001",
            AccountType.CHECKING, "EUR", new BigDecimal("700.00"), AccountStatus.ACTIVE,
            LocalDateTime.of(2026, 1, 15, 9, 30), 1L, "SOF01",
            List.of(new HolderSummary(1L, "Maria", "Petrova"), new HolderSummary(2L, "Ivan", "Petrov")));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private TransactionService transactionService;

    @Test
    void openingAnAccountReturns201WithItsHolders() throws Exception {
        when(accountService.open(any())).thenReturn(JOINT_ACCOUNT);

        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content("""
                        { "branchId": 1, "type": "CHECKING", "holderIds": [1, 2] }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.iban").value("BG18TUBK00011000000001"))
                .andExpect(jsonPath("$.balance").value(700.00))
                .andExpect(jsonPath("$.holders.length()").value(2))
                .andExpect(jsonPath("$.holders[1].firstName").value("Ivan"));
    }

    @Test
    void anAccountWithoutHoldersIs400() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content("""
                        { "branchId": 1, "type": "CHECKING", "holderIds": [] }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.holderIds").value("An account needs at least one holder"));
        verifyNoInteractions(accountService);
    }

    @Test
    void anUnknownAccountTypeIs400() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content("""
                        { "branchId": 1, "type": "GOLD", "holderIds": [1] }
                        """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accountService);
    }

    @Test
    void theStatementReturnsTheRequestedDays() throws Exception {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);
        TransactionResponse deposit = new TransactionResponse(1L, UUID.randomUUID(), TransactionType.DEPOSIT,
                new BigDecimal("700.00"), new BigDecimal("700.00"), "Salary", from.plusDays(2).atStartOfDay(), 10L, null);
        when(accountService.getStatement(10L, from, to)).thenReturn(new StatementResponse(10L,
                "BG18TUBK00011000000001", from, to, BigDecimal.ZERO, new BigDecimal("700.00"), List.of(deposit)));

        mockMvc.perform(get("/api/accounts/10/statement").param("from", "2026-11-01").param("to", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value("2026-11-01"))
                .andExpect(jsonPath("$.to").value("2026-11-30"))
                .andExpect(jsonPath("$.openingBalance").value(0))
                .andExpect(jsonPath("$.closingBalance").value(700.00))
                .andExpect(jsonPath("$.transactions[0].type").value("DEPOSIT"));
    }

    @Test
    void listingAccountsIsPaged() throws Exception {
        when(accountService.getAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(JOINT_ACCOUNT),
                PageRequest.of(1, 5), 6));

        mockMvc.perform(get("/api/accounts").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.size").value(5))
                .andExpect(jsonPath("$.page.totalElements").value(6))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(accountService).getAll(pageable.capture());
        assertThat(pageable.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
    }

    @Test
    void aPageSizeOverTheLimitIsCappedAt100() throws Exception {
        when(accountService.getAll(any(Pageable.class))).thenReturn(Page.empty());

        mockMvc.perform(get("/api/accounts").param("size", "5000")).andExpect(status().isOk());

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(accountService).getAll(pageable.capture());
        assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void aStatementWithoutAPeriodIs400() throws Exception {
        mockMvc.perform(get("/api/accounts/10/statement").param("from", "2026-11-01"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accountService);
    }

    @Test
    void dormantAccountsDefaultTo180Days() throws Exception {
        when(accountService.getDormant(180)).thenReturn(List.of(JOINT_ACCOUNT));

        mockMvc.perform(get("/api/accounts/dormant"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void closingAnAccountThatIsntEmptyIs422() throws Exception {
        when(accountService.changeStatus(10L, AccountStatus.CLOSED))
                .thenThrow(new BusinessRuleException("Only an account with a balance of 0 can be closed"));

        mockMvc.perform(patch("/api/accounts/10/status").contentType(MediaType.APPLICATION_JSON).content("""
                        { "status": "CLOSED" }
                        """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Only an account with a balance of 0 can be closed"));
    }

    @Test
    void aDepositReturns201AndTheTransaction() throws Exception {
        when(transactionService.deposit(eq(10L), any())).thenReturn(new TransactionResponse(1L, UUID.randomUUID(),
                TransactionType.DEPOSIT, new BigDecimal("50.00"), new BigDecimal("750.00"), null,
                LocalDateTime.of(2026, 11, 24, 10, 0), 10L, null));

        mockMvc.perform(post("/api/accounts/10/deposits").contentType(MediaType.APPLICATION_JSON).content("""
                        { "amount": 50.00 }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balanceAfter").value(750.00));
    }

    @Test
    void aDepositOfZeroOrWithThreeDecimalsIs400() throws Exception {
        mockMvc.perform(post("/api/accounts/10/deposits").contentType(MediaType.APPLICATION_JSON).content("""
                        { "amount": 0 }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("Must be at least 0.01"));
        mockMvc.perform(post("/api/accounts/10/deposits").contentType(MediaType.APPLICATION_JSON).content("""
                        { "amount": 10.555 }
                        """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(transactionService);
    }

    @Test
    void aWithdrawalWithoutEnoughMoneyIs422() throws Exception {
        when(transactionService.withdraw(eq(10L), any()))
                .thenThrow(new BusinessRuleException("Insufficient funds: the balance is 700.00"));

        mockMvc.perform(post("/api/accounts/10/withdrawals").contentType(MediaType.APPLICATION_JSON).content("""
                        { "amount": 5000.00, "cardId": 5 }
                        """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Insufficient funds: the balance is 700.00"));
    }

    @Test
    void addingAHolderUsesBothIdsFromThePath() throws Exception {
        when(accountService.addHolder(10L, 2L)).thenReturn(JOINT_ACCOUNT);

        mockMvc.perform(post("/api/accounts/10/holders/2")).andExpect(status().isOk());

        verify(accountService).addHolder(10L, 2L);
    }

}
