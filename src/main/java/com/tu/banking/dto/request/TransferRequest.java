package com.tu.banking.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.tu.banking.misc.BankingConstants.ValidationMessages;
import com.tu.banking.misc.BankingConstants.ValidationRules;

public record TransferRequest(
        @NotNull(message = ValidationMessages.FROM_ACCOUNT_REQUIRED)
        Long fromAccountId,

        @NotNull(message = ValidationMessages.TO_ACCOUNT_REQUIRED)
        Long toAccountId,

        @NotNull(message = ValidationMessages.AMOUNT_REQUIRED)
        @DecimalMin(value = ValidationRules.MIN_AMOUNT, message = ValidationMessages.MONEY_MIN)
        @Digits(integer = ValidationRules.MONEY_INTEGER_DIGITS, fraction = ValidationRules.MONEY_SCALE,
                message = ValidationMessages.MONEY_FORMAT)
        BigDecimal amount,

        @Size(max = ValidationRules.TRANSACTION_DESCRIPTION_MAX_LENGTH, message = ValidationMessages.DESCRIPTION_LENGTH)
        String description) {
}
