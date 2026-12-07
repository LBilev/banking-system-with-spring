package com.tu.banking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.tu.banking.misc.BankingConstants.ValidationMessages;
import com.tu.banking.misc.BankingConstants.ValidationRules;

public record BranchRequest(
        @NotBlank(message = ValidationMessages.BRANCH_CODE_REQUIRED)
        @Pattern(regexp = ValidationRules.BRANCH_CODE_PATTERN, message = ValidationMessages.BRANCH_CODE_INVALID)
        String code,

        @NotBlank(message = ValidationMessages.BRANCH_NAME_REQUIRED)
        @Size(max = ValidationRules.BRANCH_NAME_MAX_LENGTH, message = ValidationMessages.BRANCH_NAME_LENGTH)
        String name,

        @NotBlank(message = ValidationMessages.CITY_REQUIRED)
        @Size(max = ValidationRules.CITY_MAX_LENGTH, message = ValidationMessages.CITY_LENGTH)
        String city,

        @NotBlank(message = ValidationMessages.ADDRESS_REQUIRED)
        @Size(max = ValidationRules.ADDRESS_MAX_LENGTH, message = ValidationMessages.ADDRESS_LENGTH)
        String address) {
}
