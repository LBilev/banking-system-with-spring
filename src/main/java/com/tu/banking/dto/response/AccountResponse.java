package com.tu.banking.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.model.enums.AccountType;

public record AccountResponse(
        Long id,
        String iban,
        AccountType type,
        String currency,
        BigDecimal balance,
        AccountStatus status,
        LocalDateTime openedAt,
        Long branchId,
        String branchCode,
        List<HolderSummary> holders) {
}
