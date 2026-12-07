package com.tu.banking.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.tu.banking.model.enums.CardStatus;

public record CardResponse(
        Long id,
        String maskedNumber,
        LocalDate expiresAt,
        BigDecimal dailyLimit,
        CardStatus status,
        Long accountId,
        Long holderId) {
}
