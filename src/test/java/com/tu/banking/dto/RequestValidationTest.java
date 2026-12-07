package com.tu.banking.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.tu.banking.dto.request.AccountRequest;
import com.tu.banking.dto.request.BranchRequest;
import com.tu.banking.dto.request.CustomerRequest;
import com.tu.banking.dto.request.DepositRequest;
import com.tu.banking.dto.request.TransferRequest;
import com.tu.banking.model.enums.AccountType;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class RequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    void aValidCustomerHasNoViolations() {
        CustomerRequest request = new CustomerRequest("Maria", "Petrova", "0000000001", "maria@example.com",
                "+359888123456", LocalDate.of(1990, 1, 1));

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void anInvalidCustomerReportsEveryBrokenField() {
        CustomerRequest request = new CustomerRequest("M", "", "12345", "not-an-email", "0888123456",
                LocalDate.now().plusDays(1));

        assertThat(fieldsWithViolations(request))
                .containsOnlyKeys("firstName", "lastName", "nationalId", "email", "phoneNumber", "dateOfBirth")
                .containsEntry("nationalId", Set.of("National ID must be exactly 10 digits"))
                .containsEntry("firstName", Set.of("First name must be between 2 and 50 characters"));
    }

    @Test
    void thePhoneNumberIsOptional() {
        CustomerRequest request = new CustomerRequest("Maria", "Petrova", "0000000001", "maria@example.com",
                null, LocalDate.of(1990, 1, 1));

        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = { "SOF1", "sof01", "SOFI1", "SOF012" })
    void aBranchCodeMustBeThreeCapitalLettersAndTwoDigits(String code) {
        BranchRequest request = new BranchRequest(code, "Sofia Center", "Sofia", "1 Vitosha Blvd");

        assertThat(fieldsWithViolations(request)).containsOnlyKeys("code");
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "0.00", "-5.00", "0.001", "10.555" })
    void anAmountMustBePositiveWithAtMostTwoDecimals(String amount) {
        DepositRequest request = new DepositRequest(new BigDecimal(amount), null);

        assertThat(fieldsWithViolations(request)).containsOnlyKeys("amount");
    }

    @ParameterizedTest
    @ValueSource(strings = { "0.01", "10", "10.5", "99999999999999999.99" })
    void validAmountsAreAccepted(String amount) {
        assertThat(validator.validate(new DepositRequest(new BigDecimal(amount), null))).isEmpty();
    }

    @Test
    void aTransferNeedsBothAccountsAndAnAmount() {
        TransferRequest request = new TransferRequest(null, null, null, "x".repeat(141));

        assertThat(fieldsWithViolations(request))
                .containsOnlyKeys("fromAccountId", "toAccountId", "amount", "description");
    }

    @Test
    void anAccountNeedsAtLeastOneHolderAndNoNullIds() {
        assertThat(fieldsWithViolations(new AccountRequest(1L, AccountType.CHECKING, Set.of())))
                .containsEntry("holderIds", Set.of("An account needs at least one holder"));

        Set<Long> withNull = new HashSet<>();
        withNull.add(null);
        assertThat(fieldsWithViolations(new AccountRequest(1L, AccountType.CHECKING, withNull)))
                .containsOnlyKeys("holderIds[]");
    }

    private static Map<String, Set<String>> fieldsWithViolations(Object request) {
        return validator.validate(request).stream()
                .collect(Collectors.groupingBy(
                        violation -> violation.getPropertyPath().toString().replaceAll("\\.?<.*>", ""),
                        Collectors.mapping(ConstraintViolation::getMessage, Collectors.toSet())));
    }

}
