package com.tu.banking.seeder;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.tu.banking.misc.BankingConstants.SeedData;
import com.tu.banking.model.Account;
import com.tu.banking.model.Customer;
import com.tu.banking.model.Transaction;
import com.tu.banking.model.enums.TransactionType;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.BranchRepository;
import com.tu.banking.repository.CardRepository;
import com.tu.banking.repository.CustomerRepository;
import com.tu.banking.repository.TransactionRepository;

@SpringBootTest(properties = {
        "banking.seed.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:seedtest"
})
@ActiveProfiles("test")
@Transactional
class SeedDataTest {

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private DemoDataSeeder demoDataSeeder;

    @Test
    void theDemoDataIsSeeded() {
        assertThat(branchRepository.count()).isEqualTo(2);
        assertThat(customerRepository.count()).isEqualTo(4);
        assertThat(accountRepository.count()).isEqualTo(3);
        assertThat(cardRepository.count()).isEqualTo(2);
        assertThat(transactionRepository.count()).isEqualTo(9);
    }

    @Test
    void theJointAccountHasTwoHoldersAndBothHaveACard() {
        Account joint = accountRepository.findByIban(SeedData.JOINT_ACCOUNT_IBAN).orElseThrow();

        assertThat(joint.getHolders()).extracting(Customer::getNationalId)
                .containsExactlyInAnyOrder(SeedData.MARIA_NATIONAL_ID, SeedData.IVAN_NATIONAL_ID);
        assertThat(cardRepository.findByAccountId(joint.getId())).hasSize(2);
    }

    @Test
    void everyBalanceMatchesItsLedger() {
        for (Account account : accountRepository.findAll()) {
            List<Transaction> ledger = transactionRepository.findStatement(account.getId(),
                    LocalDateTime.of(2000, 1, 1, 0, 0), LocalDateTime.now().plusDays(1));
            BigDecimal sum = ledger.stream()
                    .map(transaction -> isIncoming(transaction) ? transaction.getAmount() : transaction.getAmount().negate())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            assertThat(account.getBalance()).as(account.getIban()).isEqualByComparingTo(sum);
            assertThat(ledger.getLast().getBalanceAfter()).as(account.getIban()).isEqualByComparingTo(account.getBalance());
        }
        assertThat(accountRepository.findByIban(SeedData.JOINT_ACCOUNT_IBAN).orElseThrow().getBalance())
                .isEqualByComparingTo("3600.00");
    }

    @Test
    void onlyThePlovdivAccountIsDormant() {
        assertThat(accountRepository.findDormantSince(LocalDateTime.now().minusDays(180)))
                .extracting(Account::getIban)
                .containsExactly(SeedData.DORMANT_ACCOUNT_IBAN);
    }

    @Test
    void seedingTwiceAddsNothing() throws Exception {
        demoDataSeeder.run();

        assertThat(customerRepository.count()).isEqualTo(4);
        assertThat(transactionRepository.count()).isEqualTo(9);
    }

    private static boolean isIncoming(Transaction transaction) {
        return transaction.getType() == TransactionType.DEPOSIT || transaction.getType() == TransactionType.TRANSFER_IN;
    }

}
