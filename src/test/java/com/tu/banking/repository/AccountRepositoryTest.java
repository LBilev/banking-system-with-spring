package com.tu.banking.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import com.tu.banking.model.Account;
import com.tu.banking.model.Branch;
import com.tu.banking.model.Customer;
import com.tu.banking.model.Transaction;
import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.model.enums.AccountType;
import com.tu.banking.model.enums.TransactionType;

@DataJpaTest
class AccountRepositoryTest {

    private static final LocalDateTime SINCE = LocalDateTime.of(2026, 6, 1, 0, 0);

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private CustomerRepository customerRepository;

    private Branch branch;
    private Customer maria;
    private Customer ivan;

    @BeforeEach
    void setUp() {
        branch = branchRepository.save(Branch.builder()
                .code("SOF01").name("Sofia Center").city("Sofia").address("1 Vitosha Blvd").build());
        maria = customerRepository.save(customer("Maria", "0000000001", "maria@example.com"));
        ivan = customerRepository.save(customer("Ivan", "0000000002", "ivan@example.com"));
    }

    @Test
    void findDormantSinceReturnsOldActiveAccountsWithoutRecentTransactions() {
        Account neverUsed = save("BG00TEST00000000000001", AccountStatus.ACTIVE, SINCE.minusYears(2), maria);
        Account usedLongAgo = save("BG00TEST00000000000002", AccountStatus.ACTIVE, SINCE.minusYears(1), maria);
        addTransaction(usedLongAgo, SINCE.minusDays(5));

        Account usedRecently = save("BG00TEST00000000000003", AccountStatus.ACTIVE, SINCE.minusYears(1), maria);
        addTransaction(usedRecently, SINCE.minusDays(30));
        addTransaction(usedRecently, SINCE);
        save("BG00TEST00000000000004", AccountStatus.FROZEN, SINCE.minusYears(1), maria);
        save("BG00TEST00000000000005", AccountStatus.CLOSED, SINCE.minusYears(1), maria);
        save("BG00TEST00000000000006", AccountStatus.ACTIVE, SINCE.plusDays(1), maria);

        assertThat(accountRepository.findDormantSince(SINCE))
                .extracting(Account::getId)
                .containsExactly(neverUsed.getId(), usedLongAgo.getId());
    }

    @Test
    void findByHoldersIdWalksTheManyToMany() {
        Account joint = save("BG00TEST00000000000001", AccountStatus.ACTIVE, SINCE, maria, ivan);
        Account mariasOwn = save("BG00TEST00000000000002", AccountStatus.ACTIVE, SINCE, maria);

        assertThat(accountRepository.findByHoldersId(maria.getId()))
                .extracting(Account::getId).containsExactlyInAnyOrder(joint.getId(), mariasOwn.getId());
        assertThat(accountRepository.findByHoldersId(ivan.getId()))
                .extracting(Account::getId).containsExactly(joint.getId());
    }

    @Test
    void existsByHoldersIdAndStatusNotFindsOnlyThatCustomersOpenAccounts() {
        save("BG00TEST00000000000001", AccountStatus.CLOSED, SINCE, ivan);
        save("BG00TEST00000000000002", AccountStatus.FROZEN, SINCE, maria);

        assertThat(accountRepository.existsByHoldersIdAndStatusNot(maria.getId(), AccountStatus.CLOSED)).isTrue();
        assertThat(accountRepository.existsByHoldersIdAndStatusNot(ivan.getId(), AccountStatus.CLOSED)).isFalse();
    }

    private Account save(String iban, AccountStatus status, LocalDateTime openedAt, Customer... holders) {
        Account account = Account.builder()
                .iban(iban).type(AccountType.CHECKING).status(status).openedAt(openedAt).branch(branch).build();
        account.getHolders().addAll(java.util.List.of(holders));
        return accountRepository.save(account);
    }

    private void addTransaction(Account account, LocalDateTime createdAt) {
        transactionRepository.save(Transaction.builder()
                .account(account).type(TransactionType.DEPOSIT).amount(new BigDecimal("10.00"))
                .balanceAfter(new BigDecimal("10.00")).createdAt(createdAt).build());
    }

    private static Customer customer(String firstName, String nationalId, String email) {
        return Customer.builder()
                .firstName(firstName).lastName("Petrova").nationalId(nationalId).email(email)
                .dateOfBirth(LocalDate.of(1990, 1, 1)).build();
    }

}
