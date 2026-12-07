package com.tu.banking.seeder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.tu.banking.misc.BankingConstants.SeedData;
import com.tu.banking.model.Account;
import com.tu.banking.model.Card;
import com.tu.banking.model.Transaction;
import com.tu.banking.model.enums.TransactionType;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.CardRepository;
import com.tu.banking.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
class TransactionSeeder {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CardRepository cardRepository;
    private final SeedLookup lookup;
    private final Clock clock;

    void seed() {
        LocalDateTime now = LocalDateTime.now(clock);
        Account joint = lookup.account(SeedData.JOINT_ACCOUNT_IBAN);
        Account savings = lookup.account(SeedData.SAVINGS_ACCOUNT_IBAN);
        Account dormant = lookup.account(SeedData.DORMANT_ACCOUNT_IBAN);
        Card mariasCard = card(joint, SeedData.MARIA_NATIONAL_ID);
        Card ivansCard = card(joint, SeedData.IVAN_NATIONAL_ID);

        record(dormant, TransactionType.DEPOSIT, "300.00", "Opening deposit", null, now.minusDays(400));
        record(dormant, TransactionType.WITHDRAWAL, "50.00", "Cash at the counter", null, now.minusDays(380));

        record(savings, TransactionType.DEPOSIT, "5000.00", "Opening deposit", null, now.minusDays(90));
        record(joint, TransactionType.DEPOSIT, "2500.00", "Salary Maria", null, now.minusDays(60));
        record(joint, TransactionType.WITHDRAWAL, "120.00", "ATM withdrawal", mariasCard, now.minusDays(45));
        record(joint, TransactionType.DEPOSIT, "1800.00", "Salary Ivan", null, now.minusDays(30));

        UUID savingsTransfer = UUID.randomUUID();
        record(joint, TransactionType.TRANSFER_OUT, "500.00", "Monthly savings", null, savingsTransfer, now.minusDays(20));
        record(savings, TransactionType.TRANSFER_IN, "500.00", "Monthly savings", null, savingsTransfer, now.minusDays(20));

        record(joint, TransactionType.WITHDRAWAL, "80.00", "ATM withdrawal", ivansCard, now.minusDays(2));

        accountRepository.save(joint);
        accountRepository.save(savings);
        accountRepository.save(dormant);
    }

    private Card card(Account account, String holderNationalId) {
        Long holderId = lookup.customer(holderNationalId).getId();
        return cardRepository.findByAccountIdAndHolderId(account.getId(), holderId).getFirst();
    }

    private void record(Account account, TransactionType type, String amount, String description, Card card,
            LocalDateTime createdAt) {
        record(account, type, amount, description, card, UUID.randomUUID(), createdAt);
    }

    private void record(Account account, TransactionType type, String amount, String description, Card card,
            UUID reference, LocalDateTime createdAt) {
        BigDecimal value = new BigDecimal(amount);
        boolean incoming = type == TransactionType.DEPOSIT || type == TransactionType.TRANSFER_IN;
        account.setBalance(incoming ? account.getBalance().add(value) : account.getBalance().subtract(value));
        transactionRepository.save(Transaction.builder()
                .account(account).type(type).amount(value).balanceAfter(account.getBalance())
                .description(description).card(card).reference(reference).createdAt(createdAt)
                .build());
    }

}
