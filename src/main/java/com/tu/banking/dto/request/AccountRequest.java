package com.tu.banking.dto.request;

import java.util.Set;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import com.tu.banking.misc.BankingConstants.ValidationMessages;
import com.tu.banking.model.enums.AccountType;

public record AccountRequest(
        @NotNull(message = ValidationMessages.BRANCH_REQUIRED)
        Long branchId,

        @NotNull(message = ValidationMessages.ACCOUNT_TYPE_REQUIRED)
        AccountType type,

        @NotEmpty(message = ValidationMessages.HOLDERS_REQUIRED)
        Set<@NotNull(message = ValidationMessages.HOLDER_ID_REQUIRED) Long> holderIds) {
}
