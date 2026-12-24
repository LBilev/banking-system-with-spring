package com.tu.banking.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.banking.dto.request.DepositRequest;
import com.tu.banking.dto.request.TransferRequest;
import com.tu.banking.dto.request.WithdrawalRequest;
import com.tu.banking.dto.response.TransactionResponse;
import com.tu.banking.dto.response.TransferResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.exception.ConflictException;
import com.tu.banking.mapper.TransactionMapper;
import com.tu.banking.misc.BankingConstants.Defaults;
import com.tu.banking.misc.BankingConstants.ExceptionMessages;
import com.tu.banking.model.Account;
import com.tu.banking.model.Card;
import com.tu.banking.model.Transaction;
import com.tu.banking.model.TransferReceipt;
import com.tu.banking.model.enums.CardStatus;
import com.tu.banking.model.enums.TransactionType;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.TransactionRepository;
import com.tu.banking.repository.TransferReceiptRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final AccountService accountService;
    private final CardService cardService;
    private final TransactionMapper transactionMapper;
    private final TransferReceiptRepository transferReceiptRepository;
    private final Clock clock;

    public TransactionResponse deposit(Long accountId, DepositRequest request) {
        Account account = accountService.findActiveAccount(accountId);
        requireRoom(account, request.amount());
        account.setBalance(account.getBalance().add(request.amount()));
        accountRepository.save(account);
        Transaction deposit = record(account, TransactionType.DEPOSIT, request.amount(), request.description(),
                null, UUID.randomUUID(), LocalDateTime.now(clock));
        return transactionMapper.toResponse(deposit);
    }

    public TransactionResponse withdraw(Long accountId, WithdrawalRequest request) {
        Account account = accountService.findActiveAccount(accountId);
        LocalDateTime now = LocalDateTime.now(clock);
        Card card = request.cardId() == null ? null : usableCard(request.cardId(), accountId, request.amount(), now);
        requireFunds(account, request.amount());

        account.setBalance(account.getBalance().subtract(request.amount()));
        accountRepository.save(account);
        Transaction withdrawal = record(account, TransactionType.WITHDRAWAL, request.amount(), request.description(),
                card, UUID.randomUUID(), now);
        return transactionMapper.toResponse(withdrawal);
    }

    public TransferResponse transfer(TransferRequest request, UUID requestKey) {
        Objects.requireNonNull(requestKey, "Idempotency key is required");
        if (request.fromAccountId().equals(request.toAccountId())) {
            throw new BusinessRuleException(ExceptionMessages.SAME_ACCOUNT_TRANSFER);
        }
        // All transfers acquire account locks in the same order.
        accountService.lockAccount(Math.min(request.fromAccountId(), request.toAccountId()));
        accountService.lockAccount(Math.max(request.fromAccountId(), request.toAccountId()));
        var existing = transferReceiptRepository.findBySourceIdAndRequestKey(request.fromAccountId(), requestKey);
        if (existing.isPresent()) {
            TransferReceipt receipt = existing.get();
            if (!receipt.getDestinationId().equals(request.toAccountId())
                    || receipt.getAmount().compareTo(request.amount()) != 0
                    || !Objects.equals(receipt.getDescription(), request.description())) {
                throw new ConflictException("This idempotency key was already used for a different transfer");
            }
            var entries = transactionRepository.findByReferenceOrderByIdAsc(receipt.getReference());
            return new TransferResponse(receipt.getReference(), transactionMapper.toResponse(entries.get(0)),
                    transactionMapper.toResponse(entries.get(1)));
        }
        TransferResponse response = transfer(request);
        transferReceiptRepository.save(TransferReceipt.builder()
                .reference(response.reference()).sourceId(request.fromAccountId()).requestKey(requestKey)
                .destinationId(request.toAccountId()).amount(request.amount()).description(request.description()).build());
        return response;
    }

    TransferResponse transfer(TransferRequest request) {
        if (request.fromAccountId().equals(request.toAccountId())) {
            throw new BusinessRuleException(ExceptionMessages.SAME_ACCOUNT_TRANSFER);
        }
        Account from = accountService.findActiveAccount(request.fromAccountId());
        Account to = accountService.findActiveAccount(request.toAccountId());
        if (!from.getCurrency().equals(to.getCurrency())) {
            throw new BusinessRuleException(
                    ExceptionMessages.CURRENCY_MISMATCH.formatted(from.getCurrency(), to.getCurrency()));
        }
        requireFunds(from, request.amount());
        requireRoom(to, request.amount());

        from.setBalance(from.getBalance().subtract(request.amount()));
        to.setBalance(to.getBalance().add(request.amount()));
        accountRepository.save(from);
        accountRepository.save(to);

        UUID reference = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
        Transaction outgoing = record(from, TransactionType.TRANSFER_OUT, request.amount(), request.description(),
                null, reference, now);
        Transaction incoming = record(to, TransactionType.TRANSFER_IN, request.amount(), request.description(),
                null, reference, now);
        return new TransferResponse(reference, transactionMapper.toResponse(outgoing),
                transactionMapper.toResponse(incoming));
    }

    private Card usableCard(Long cardId, Long accountId, BigDecimal amount, LocalDateTime now) {
        Card card = cardService.findCard(cardId);
        if (!card.getAccount().getId().equals(accountId)) {
            throw new BusinessRuleException(ExceptionMessages.CARD_NOT_FOR_ACCOUNT.formatted(cardId, accountId));
        }
        if (card.getStatus() == CardStatus.BLOCKED) {
            throw new BusinessRuleException(ExceptionMessages.CARD_BLOCKED.formatted(cardId));
        }
        LocalDate today = now.toLocalDate();
        if (card.getExpiresAt().isBefore(today)) {
            throw new BusinessRuleException(ExceptionMessages.CARD_EXPIRED.formatted(cardId, card.getExpiresAt()));
        }
        BigDecimal withdrawnToday = transactionRepository.sumCardWithdrawalsSince(cardId, today.atStartOfDay());
        if (withdrawnToday.add(amount).compareTo(card.getDailyLimit()) > 0) {
            throw new BusinessRuleException(
                    ExceptionMessages.DAILY_LIMIT_EXCEEDED.formatted(card.getDailyLimit(), withdrawnToday));
        }
        return card;
    }

    private static void requireRoom(Account account, BigDecimal amount) {
        if (account.getBalance().add(amount).compareTo(Defaults.MAX_BALANCE) > 0) {
            throw new BusinessRuleException(ExceptionMessages.MAX_BALANCE_EXCEEDED.formatted(Defaults.MAX_BALANCE));
        }
    }

    private static void requireFunds(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new BusinessRuleException(ExceptionMessages.INSUFFICIENT_FUNDS.formatted(account.getBalance()));
        }
    }

    private Transaction record(Account account, TransactionType type, BigDecimal amount, String description,
            Card card, UUID reference, LocalDateTime createdAt) {
        return transactionRepository.save(Transaction.builder()
                .account(account)
                .type(type)
                .amount(amount)
                .balanceAfter(account.getBalance())
                .description(description)
                .card(card)
                .reference(reference)
                .createdAt(createdAt)
                .build());
    }

}
