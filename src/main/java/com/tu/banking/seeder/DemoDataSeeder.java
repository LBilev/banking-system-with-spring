package com.tu.banking.seeder;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.tu.banking.misc.BankingConstants.LogMessages;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.BranchRepository;
import com.tu.banking.repository.CardRepository;
import com.tu.banking.repository.CustomerRepository;
import com.tu.banking.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "banking.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private final BranchRepository branchRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;

    private final BranchSeeder branchSeeder;
    private final CustomerSeeder customerSeeder;
    private final AccountSeeder accountSeeder;
    private final CardSeeder cardSeeder;
    private final TransactionSeeder transactionSeeder;

    @Override
    @Transactional
    public void run(String... args) {
        if (!isDatabaseEmpty()) {
            log.info(LogMessages.ALREADY_SEEDED);
            return;
        }

        branchSeeder.seed();
        customerSeeder.seed();
        accountSeeder.seed();
        cardSeeder.seed();
        transactionSeeder.seed();

        log.info(LogMessages.SEEDED);
    }

    private boolean isDatabaseEmpty() {
        return branchRepository.count() == 0
                && customerRepository.count() == 0
                && accountRepository.count() == 0
                && cardRepository.count() == 0
                && transactionRepository.count() == 0;
    }

}
