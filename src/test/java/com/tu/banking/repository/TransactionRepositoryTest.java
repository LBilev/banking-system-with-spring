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
import com.tu.banking.model.Card;
import com.tu.banking.model.Customer;
import com.tu.banking.model.Transaction;
import com.tu.banking.model.enums.AccountType;
import com.tu.banking.model.enums.TransactionType;

@DataJpaTest
class TransactionRepositoryTest {

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private CardRepository cardRepository;

    private Account account;
    private Account otherAccount;
    private Card card;
    private Card otherCard;

    @BeforeEach
    void setUp() {
        Branch branch = branchRepository.save(Branch.builder()
                .code("SOF01").name("Sofia Center").city("Sofia").address("1 Vitosha Blvd").build());
        Customer customer = customerRepository.save(Customer.builder()
                .firstName("Maria").lastName("Petrova").nationalId("0000000001").email("maria@example.com")
                .dateOfBirth(LocalDate.of(1990, 1, 1)).build());

        account = accountRepository.save(account(branch, customer, "BG00TEST00000000000001"));
        otherAccount = accountRepository.save(account(branch, customer, "BG00TEST00000000000002"));
        card = cardRepository.save(card(account, customer));
        otherCard = cardRepository.save(card(account, customer));
    }

    @Test
    void sumCardWithdrawalsSinceCountsOnlyThisCardsWithdrawalsFromToday() {
        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        LocalDateTime today = startOfToday.plusMinutes(1);

        save(account, card, TransactionType.WITHDRAWAL, "50.00", today);
        save(account, card, TransactionType.WITHDRAWAL, "30.00", startOfToday);
        save(account, card, TransactionType.WITHDRAWAL, "100.00", startOfToday.minusSeconds(1));
        save(account, otherCard, TransactionType.WITHDRAWAL, "70.00", today);
        save(account, null, TransactionType.WITHDRAWAL, "40.00", today);
        save(account, null, TransactionType.DEPOSIT, "500.00", today);

        assertThat(transactionRepository.sumCardWithdrawalsSince(card.getId(), startOfToday)).isEqualByComparingTo("80.00");
    }

    @Test
    void sumCardWithdrawalsSinceIsZeroWhenTheCardHasNoWithdrawals() {
        assertThat(transactionRepository.sumCardWithdrawalsSince(card.getId(), LocalDate.now().atStartOfDay()))
                .isEqualByComparingTo("0");
    }

    @Test
    void findStatementReturnsTheAccountsTransactionsInTheHalfOpenRangeOldestFirst() {
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 2, 1, 0, 0);

        Transaction midJanuary = save(account, null, TransactionType.WITHDRAWAL, "20.00", from.plusDays(14));
        Transaction firstInstant = save(account, null, TransactionType.DEPOSIT, "100.00", from);
        save(account, null, TransactionType.DEPOSIT, "10.00", from.minusSeconds(1));
        save(account, null, TransactionType.DEPOSIT, "10.00", to);
        save(otherAccount, null, TransactionType.DEPOSIT, "10.00", from.plusDays(9));

        assertThat(transactionRepository.findStatement(account.getId(), from, to))
                .extracting(Transaction::getId)
                .containsExactly(firstInstant.getId(), midJanuary.getId());
    }

    @Test
    void theLastTransactionBeforeAPeriodGivesItsOpeningBalance() {
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 0, 0);
        save(account, null, TransactionType.DEPOSIT, "100.00", from.minusDays(10));
        Transaction lastBefore = save(account, null, TransactionType.DEPOSIT, "50.00", from.minusDays(1));
        save(account, null, TransactionType.DEPOSIT, "25.00", from);

        assertThat(transactionRepository.findFirstByAccountIdAndCreatedAtBeforeOrderByCreatedAtDescIdDesc(account.getId(), from))
                .get().extracting(Transaction::getId).isEqualTo(lastBefore.getId());
        assertThat(transactionRepository.findFirstByAccountIdAndCreatedAtBeforeOrderByCreatedAtDescIdDesc(otherAccount.getId(), from))
                .isEmpty();
    }

    private Transaction save(Account account, Card card, TransactionType type, String amount, LocalDateTime createdAt) {
        return transactionRepository.save(transaction(account, card, type, amount, createdAt).build());
    }

    private static Transaction.TransactionBuilder transaction(Account account, Card card, TransactionType type,
            String amount, LocalDateTime createdAt) {
        return Transaction.builder()
                .account(account).card(card).type(type).amount(new BigDecimal(amount))
                .balanceAfter(BigDecimal.ZERO).createdAt(createdAt);
    }

    private static Account account(Branch branch, Customer holder, String iban) {
        Account account = Account.builder().iban(iban).type(AccountType.CHECKING).branch(branch).build();
        account.getHolders().add(holder);
        return account;
    }

    private static Card card(Account account, Customer holder) {
        return Card.builder()
                .maskedNumber("**** **** **** 4821").expiresAt(LocalDate.now().plusYears(4))
                .dailyLimit(new BigDecimal("200.00")).account(account).holder(holder).build();
    }

}
