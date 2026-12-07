package com.tu.banking.seeder;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Component;

import com.tu.banking.misc.BankingConstants.SeedData;
import com.tu.banking.model.Account;
import com.tu.banking.model.Branch;
import com.tu.banking.model.Customer;
import com.tu.banking.model.enums.AccountType;
import com.tu.banking.repository.AccountRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
class AccountSeeder {

    private final AccountRepository accountRepository;
    private final SeedLookup lookup;
    private final Clock clock;

    void seed() {
        LocalDateTime now = LocalDateTime.now(clock);
        Branch sofia = lookup.branch(SeedData.SOFIA_BRANCH);
        Customer maria = lookup.customer(SeedData.MARIA_NATIONAL_ID);

        accountRepository.saveAll(List.of(
                account(SeedData.JOINT_ACCOUNT_IBAN, AccountType.CHECKING, sofia, now.minusYears(2),
                        maria, lookup.customer(SeedData.IVAN_NATIONAL_ID)),
                account(SeedData.SAVINGS_ACCOUNT_IBAN, AccountType.SAVINGS, sofia, now.minusYears(1),
                        maria),
                account(SeedData.DORMANT_ACCOUNT_IBAN, AccountType.CHECKING, lookup.branch(SeedData.PLOVDIV_BRANCH),
                        now.minusYears(3), lookup.customer(SeedData.ELENA_NATIONAL_ID))));
    }

    private static Account account(String iban, AccountType type, Branch branch, LocalDateTime openedAt,
            Customer... holders) {
        Account account = Account.builder().iban(iban).type(type).branch(branch).openedAt(openedAt).build();
        account.getHolders().addAll(List.of(holders));
        return account;
    }

}
