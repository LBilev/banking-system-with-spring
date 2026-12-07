package com.tu.banking.dto.response;

import java.time.LocalDate;

public record CustomerResponse(
        Long id,
        String firstName,
        String lastName,
        String nationalId,
        String email,
        String phoneNumber,
        LocalDate dateOfBirth) {
}
