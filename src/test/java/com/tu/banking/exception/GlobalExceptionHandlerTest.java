package com.tu.banking.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.SQLException;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tu.banking.misc.BankingConstants.ExceptionMessages;
import com.tu.banking.model.Account;

class GlobalExceptionHandlerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void aBrokenBusinessRuleIs422() throws Exception {
        mockMvc.perform(get("/business-rule"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Insufficient funds"));
    }

    @Test
    void aConcurrentUpdateIs409() throws Exception {
        mockMvc.perform(get("/optimistic-lock"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(ExceptionMessages.CONCURRENT_UPDATE));
    }

    @Test
    void aDeadlockIs409() throws Exception {
        mockMvc.perform(get("/deadlock"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(ExceptionMessages.CONCURRENT_UPDATE));
    }

    @Test
    void aUniqueConstraintViolationIs409WithoutLeakingSqlDetails() throws Exception {
        mockMvc.perform(get("/data-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(ExceptionMessages.DATA_CONFLICT));
    }

    @Test
    void anotherDatabaseErrorIsNotPassedOffAsAConflict() throws Exception {
        mockMvc.perform(get("/numeric-overflow"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value(ExceptionMessages.DATA_NOT_SAVED));
    }

    @Test
    void aMissingResourceIs404() throws Exception {
        mockMvc.perform(get("/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Account 1 not found"));
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/business-rule")
        void businessRule() {
            throw new BusinessRuleException("Insufficient funds");
        }

        @GetMapping("/optimistic-lock")
        void optimisticLock() {
            throw new ObjectOptimisticLockingFailureException(Account.class, 1L);
        }

        @GetMapping("/deadlock")
        void deadlock() {
            throw new CannotAcquireLockException("deadlock detected");
        }

        @GetMapping("/data-integrity")
        void dataIntegrity() {
            throw new DataIntegrityViolationException("duplicate key", new ConstraintViolationException(
                    "duplicate key", new SQLException("duplicate key", "23505"), ConstraintKind.UNIQUE, "uk_email"));
        }

        @GetMapping("/numeric-overflow")
        void numericOverflow() {
            throw new DataIntegrityViolationException("numeric field overflow", new SQLException("overflow", "22003"));
        }

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Account 1 not found");
        }

    }

}
