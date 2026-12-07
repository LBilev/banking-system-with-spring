package com.tu.banking.seeder;

import org.springframework.stereotype.Component;

import com.tu.banking.misc.BankingConstants.ExceptionMessages;
import com.tu.banking.model.Account;
import com.tu.banking.model.Branch;
import com.tu.banking.model.Customer;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.BranchRepository;
import com.tu.banking.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
class SeedLookup {

    private final BranchRepository branchRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;

    Branch branch(String code) {
        return branchRepository.findByCode(code)
                .orElseThrow(() -> new IllegalStateException(ExceptionMessages.SEED_ROW_MISSING.formatted("branch", code)));
    }

    Customer customer(String nationalId) {
        return customerRepository.findByNationalId(nationalId)
                .orElseThrow(() -> new IllegalStateException(
                        ExceptionMessages.SEED_ROW_MISSING.formatted("customer", nationalId)));
    }

    Account account(String iban) {
        return accountRepository.findByIban(iban)
                .orElseThrow(() -> new IllegalStateException(ExceptionMessages.SEED_ROW_MISSING.formatted("account", iban)));
    }

}
