package com.tu.banking.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashSet;

import com.tu.banking.model.Account;
import com.tu.banking.model.Branch;
import com.tu.banking.model.Card;
import com.tu.banking.model.Customer;
import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.model.enums.AccountType;
import com.tu.banking.model.enums.CardStatus;

final class ServiceTestData {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-24T10:00:00Z"), ZoneOffset.UTC);
    static final LocalDate TODAY = LocalDate.now(CLOCK);
    static final LocalDateTime NOW = LocalDateTime.now(CLOCK);

    private ServiceTestData() {
    }

    static Branch branch(long id) {
        return Branch.builder().id(id).code("SOF01").name("Sofia Center").city("Sofia").address("1 Vitosha Blvd").build();
    }

    static Customer customer(long id) {
        return Customer.builder()
                .id(id).firstName("Customer").lastName("Number" + id).nationalId("%010d".formatted(id))
                .email("customer" + id + "@example.com").dateOfBirth(LocalDate.of(1990, 1, 1))
                .build();
    }

    static Account account(long id, String balance, Customer... holders) {
        return Account.builder()
                .id(id).iban("BG00TEST0000000000000" + id).type(AccountType.CHECKING)
                .balance(new BigDecimal(balance)).status(AccountStatus.ACTIVE).openedAt(NOW.minusYears(1))
                .branch(branch(1))
                .holders(new HashSet<>(Arrays.asList(holders)))
                .build();
    }

    static Card card(long id, Account account, Customer holder, String dailyLimit) {
        return Card.builder()
                .id(id).maskedNumber("**** **** **** 4821").expiresAt(TODAY.plusYears(2))
                .dailyLimit(new BigDecimal(dailyLimit)).status(CardStatus.ACTIVE)
                .account(account).holder(holder)
                .build();
    }

}
