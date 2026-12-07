package com.tu.banking.dto.request;

import jakarta.validation.constraints.NotNull;

import com.tu.banking.misc.BankingConstants.ValidationMessages;
import com.tu.banking.model.enums.AccountStatus;

public record AccountStatusRequest(
        @NotNull(message = ValidationMessages.ACCOUNT_STATUS_REQUIRED)
        AccountStatus status) {
}
