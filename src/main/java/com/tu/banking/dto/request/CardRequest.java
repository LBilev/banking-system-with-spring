package com.tu.banking.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import com.tu.banking.misc.BankingConstants.ValidationMessages;
import com.tu.banking.misc.BankingConstants.ValidationRules;

public record CardRequest(
        @NotNull(message = ValidationMessages.ACCOUNT_REQUIRED)
        Long accountId,

        @NotNull(message = ValidationMessages.HOLDER_REQUIRED)
        Long holderId,

        @NotNull(message = ValidationMessages.DAILY_LIMIT_REQUIRED)
        @DecimalMin(value = ValidationRules.MIN_AMOUNT, message = ValidationMessages.MONEY_MIN)
        @Digits(integer = ValidationRules.MONEY_INTEGER_DIGITS, fraction = ValidationRules.MONEY_SCALE,
                message = ValidationMessages.MONEY_FORMAT)
        BigDecimal dailyLimit) {
}
