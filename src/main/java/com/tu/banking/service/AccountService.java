package com.tu.banking.service;


import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.tu.banking.dto.request.AccountRequest;
import com.tu.banking.dto.response.AccountResponse;
import com.tu.banking.dto.response.StatementResponse;
import com.tu.banking.dto.response.TransactionResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.exception.ConflictException;
import com.tu.banking.exception.ResourceNotFoundException;
import com.tu.banking.mapper.AccountMapper;
import com.tu.banking.mapper.TransactionMapper;
import com.tu.banking.misc.BankingConstants.Defaults;
import com.tu.banking.misc.BankingConstants.ExceptionMessages;
import com.tu.banking.model.Account;
import com.tu.banking.model.Card;
import com.tu.banking.model.Customer;
import com.tu.banking.model.Transaction;
import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.model.enums.CardStatus;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.CardRepository;
import com.tu.banking.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;
    private final BranchService branchService;
    private final CustomerService customerService;
    private final AccountMapper accountMapper;
    private final TransactionMapper transactionMapper;
    private final IbanGenerator ibanGenerator;
    private final AccountInsertService accountInsertService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Page<AccountResponse> getAll(Pageable pageable) {
        return accountRepository.findAll(pageable).map(accountMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public AccountResponse getById(Long id) {
        return accountMapper.toResponse(findAccount(id));
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getByCustomer(Long customerId) {
        customerService.findCustomer(customerId);
        return accountRepository.findByHoldersId(customerId).stream().map(accountMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getDormant(int days) {
        if (days < 1) {
            throw new BusinessRuleException(ExceptionMessages.INVALID_DORMANT_DAYS);
        }
        return accountRepository.findDormantSince(LocalDateTime.now(clock).minusDays(days)).stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public AccountResponse open(AccountRequest request) {
        for (int attempt = 0; attempt < 10; attempt++) {
            Account account = accountMapper.toEntity(request);
            account.setBranch(branchService.findBranch(request.branchId()));
            request.holderIds().forEach(customerId -> account.getHolders().add(customerService.findCustomer(customerId)));
            String iban = ibanGenerator.generate(account.getBranch(), account.getType());
            if (accountRepository.existsByIban(iban)) {
                continue;
            }
            account.setIban(iban);
            account.setOpenedAt(LocalDateTime.now(clock));
            try {
                return accountInsertService.insert(account);
            } catch (DataIntegrityViolationException ex) {
                // Retry only when the generated IBAN is already present.
                if (!accountRepository.existsByIban(iban)) {
                    throw ex;
                }
            }
        }
        throw new ConflictException("Could not allocate a unique IBAN; please retry");
    }

    public AccountResponse addHolder(Long accountId, Long customerId) {
        Account account = lockAccount(accountId);
        requireNotClosed(account);
        Customer customer = customerService.findCustomer(customerId);
        if (isHolder(account, customerId)) {
            throw new ConflictException(ExceptionMessages.ALREADY_HOLDER.formatted(customerId, accountId));
        }
        account.getHolders().add(customer);
        return accountMapper.toResponse(accountRepository.save(account));
    }

    public AccountResponse removeHolder(Long accountId, Long customerId) {
        Account account = lockAccount(accountId);
        requireNotClosed(account);
        if (!isHolder(account, customerId)) {
            throw new BusinessRuleException(ExceptionMessages.NOT_A_HOLDER.formatted(customerId, accountId));
        }
        if (account.getHolders().size() == 1) {
            throw new BusinessRuleException(ExceptionMessages.LAST_HOLDER);
        }
        account.getHolders().removeIf(holder -> holder.getId().equals(customerId));
        cardRepository.findByAccountIdAndHolderId(accountId, customerId).forEach(this::block);
        return accountMapper.toResponse(accountRepository.save(account));
    }

    public AccountResponse changeStatus(Long id, AccountStatus status) {
        Account account = lockAccount(id);
        requireNotClosed(account);
        if (status == AccountStatus.CLOSED) {
            if (account.getBalance().signum() != 0) {
                throw new BusinessRuleException(ExceptionMessages.ACCOUNT_BALANCE_NOT_ZERO);
            }
            cardRepository.findByAccountId(id).forEach(this::block);
        }
        account.setStatus(status);
        return accountMapper.toResponse(accountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public StatementResponse getStatement(Long id, LocalDate firstDay, LocalDate lastDay) {
        Account account = findAccount(id);
        requireValidPeriod(firstDay, lastDay);
        LocalDateTime from = firstDay.atStartOfDay();
        LocalDateTime to = lastDay.plusDays(1).atStartOfDay();
        BigDecimal openingBalance = transactionRepository
                .findFirstByAccountIdAndCreatedAtBeforeOrderByCreatedAtDescIdDesc(id, from)
                .map(Transaction::getBalanceAfter)
                .orElse(BigDecimal.ZERO);
        List<Transaction> transactions = transactionRepository.findStatement(id, from, to);
        BigDecimal closingBalance = transactions.isEmpty()
                ? openingBalance
                : transactions.getLast().getBalanceAfter();
        List<TransactionResponse> lines = transactions.stream().map(transactionMapper::toResponse).toList();
        return new StatementResponse(id, account.getIban(), firstDay, lastDay, openingBalance, closingBalance, lines);
    }

    @Transactional(readOnly = true)
    public Account findAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ExceptionMessages.ACCOUNT_NOT_FOUND.formatted(id)));
    }

    @Transactional(readOnly = true)
    public Account findActiveAccount(Long id) {
        Account account = findAccount(id);
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException(ExceptionMessages.ACCOUNT_NOT_ACTIVE.formatted(id, account.getStatus()));
        }
        return account;
    }

    public Account lockAccount(Long id) {
        return accountRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException(ExceptionMessages.ACCOUNT_NOT_FOUND.formatted(id)));
    }

    public Account lockActiveAccount(Long id) {
        Account account = lockAccount(id);
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException(ExceptionMessages.ACCOUNT_NOT_ACTIVE.formatted(id, account.getStatus()));
        }
        return account;
    }

    private static void requireValidPeriod(LocalDate firstDay, LocalDate lastDay) {
        if (firstDay.isBefore(Defaults.EARLIEST_STATEMENT_DATE) || lastDay.isAfter(Defaults.LATEST_STATEMENT_DATE)) {
            throw new BusinessRuleException(ExceptionMessages.STATEMENT_DATES_OUT_OF_RANGE
                    .formatted(Defaults.EARLIEST_STATEMENT_DATE, Defaults.LATEST_STATEMENT_DATE));
        }
        if (firstDay.isAfter(lastDay)) {
            throw new BusinessRuleException(ExceptionMessages.INVALID_PERIOD);
        }
    }

    private void requireNotClosed(Account account) {
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new BusinessRuleException(ExceptionMessages.ACCOUNT_CLOSED.formatted(account.getId()));
        }
    }

    private static boolean isHolder(Account account, Long customerId) {
        return account.getHolders().stream().anyMatch(holder -> holder.getId().equals(customerId));
    }

    private void block(Card card) {
        card.setStatus(CardStatus.BLOCKED);
        cardRepository.save(card);
    }

}
