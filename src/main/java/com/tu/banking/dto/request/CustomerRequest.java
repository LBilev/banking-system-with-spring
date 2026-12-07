package com.tu.banking.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.tu.banking.misc.BankingConstants.ValidationMessages;
import com.tu.banking.misc.BankingConstants.ValidationRules;

public record CustomerRequest(
        @NotBlank(message = ValidationMessages.FIRST_NAME_REQUIRED)
        @Size(min = ValidationRules.FIRST_NAME_MIN_LENGTH, max = ValidationRules.FIRST_NAME_MAX_LENGTH,
                message = ValidationMessages.FIRST_NAME_LENGTH)
        String firstName,

        @NotBlank(message = ValidationMessages.LAST_NAME_REQUIRED)
        @Size(min = ValidationRules.LAST_NAME_MIN_LENGTH, max = ValidationRules.LAST_NAME_MAX_LENGTH,
                message = ValidationMessages.LAST_NAME_LENGTH)
        String lastName,

        @NotBlank(message = ValidationMessages.NATIONAL_ID_REQUIRED)
        @Pattern(regexp = ValidationRules.NATIONAL_ID_PATTERN, message = ValidationMessages.NATIONAL_ID_INVALID)
        String nationalId,

        @NotBlank(message = ValidationMessages.EMAIL_REQUIRED)
        @Email(message = ValidationMessages.EMAIL_INVALID)
        @Size(max = ValidationRules.EMAIL_MAX_LENGTH, message = ValidationMessages.EMAIL_LENGTH)
        String email,

        @Pattern(regexp = ValidationRules.PHONE_NUMBER_PATTERN, message = ValidationMessages.PHONE_NUMBER_INVALID)
        String phoneNumber,

        @NotNull(message = ValidationMessages.DATE_OF_BIRTH_REQUIRED)
        @Past(message = ValidationMessages.DATE_OF_BIRTH_PAST)
        LocalDate dateOfBirth) {
}
