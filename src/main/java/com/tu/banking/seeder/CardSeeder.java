package com.tu.banking.seeder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import com.tu.banking.misc.BankingConstants.SeedData;
import com.tu.banking.model.Account;
import com.tu.banking.model.Card;
import com.tu.banking.repository.CardRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
class CardSeeder {

    private final CardRepository cardRepository;
    private final SeedLookup lookup;
    private final Clock clock;

    void seed() {
        LocalDate today = LocalDate.now(clock);
        Account joint = lookup.account(SeedData.JOINT_ACCOUNT_IBAN);

        cardRepository.saveAll(List.of(
                Card.builder()
                        .maskedNumber("**** **** **** 4821").expiresAt(today.plusYears(3))
                        .dailyLimit(new BigDecimal("500.00"))
                        .account(joint).holder(lookup.customer(SeedData.MARIA_NATIONAL_ID))
                        .build(),
                Card.builder()
                        .maskedNumber("**** **** **** 7395").expiresAt(today.plusYears(2))
                        .dailyLimit(new BigDecimal("300.00"))
                        .account(joint).holder(lookup.customer(SeedData.IVAN_NATIONAL_ID))
                        .build()));
    }

}
