package com.tu.banking.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.tu.banking.model.enums.TransactionType;

public record TransactionResponse(
        Long id,
        UUID reference,
        TransactionType type,
        BigDecimal amount,
        BigDecimal balanceAfter,
        String description,
        LocalDateTime createdAt,
        Long accountId,
        Long cardId) {
}
