package com.tu.banking.service;

import static com.tu.banking.service.ServiceTestData.CLOCK;
import static com.tu.banking.service.ServiceTestData.NOW;
import static com.tu.banking.service.ServiceTestData.TODAY;
import static com.tu.banking.service.ServiceTestData.account;
import static com.tu.banking.service.ServiceTestData.branch;
import static com.tu.banking.service.ServiceTestData.card;
import static com.tu.banking.service.ServiceTestData.customer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.springframework.dao.DataIntegrityViolationException;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.banking.dto.request.AccountRequest;
import com.tu.banking.dto.response.AccountResponse;
import com.tu.banking.dto.response.StatementResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.exception.ConflictException;
import com.tu.banking.exception.ResourceNotFoundException;
import com.tu.banking.mapper.AccountMapper;
import com.tu.banking.mapper.TransactionMapper;
import com.tu.banking.model.Account;
import com.tu.banking.model.Card;
import com.tu.banking.model.Customer;
import com.tu.banking.model.Transaction;
import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.model.enums.AccountType;
import com.tu.banking.model.enums.CardStatus;
import com.tu.banking.model.enums.TransactionType;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.CardRepository;
import com.tu.banking.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private BranchService branchService;

    @Mock
    private CustomerService customerService;

    @Mock
    private IbanGenerator ibanGenerator;

    private AccountService accountService;

    private final Customer maria = customer(1);
    private final Customer ivan = customer(2);

    @BeforeEach
    void setUp() {
        accountService = new AccountService(accountRepository, cardRepository, transactionRepository, branchService,
                customerService, Mappers.getMapper(AccountMapper.class), Mappers.getMapper(TransactionMapper.class),
                ibanGenerator, new AccountInsertService(accountRepository, Mappers.getMapper(AccountMapper.class)), CLOCK); 
        lenient().when(accountRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(accountRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0)); 
    }

    @Test
    void openingAJointAccountSetsTheBranchHoldersIbanAndDate() {
        when(branchService.findBranch(1L)).thenReturn(branch(1));
        when(customerService.findCustomer(1L)).thenReturn(maria);
        when(customerService.findCustomer(2L)).thenReturn(ivan);
        when(ibanGenerator.generate(any(), any())).thenReturn("BG00TAKEN", "BG00FREE");
        when(accountRepository.existsByIban("BG00TAKEN")).thenReturn(true);

        AccountResponse response = accountService.open(new AccountRequest(1L, AccountType.CHECKING, Set.of(1L, 2L)));

        assertThat(response.iban()).isEqualTo("BG00FREE");
        assertThat(response.branchCode()).isEqualTo("SOF01");
        assertThat(response.holders()).extracting("id").containsExactly(1L, 2L);
        assertThat(response.openedAt()).isEqualTo(NOW);
        assertThat(response.balance()).isEqualByComparingTo("0");
        assertThat(response.status()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void anAccountCantBeOpenedForADeletedCustomer() {
        when(branchService.findBranch(1L)).thenReturn(branch(1));
        when(customerService.findCustomer(1L)).thenThrow(new ResourceNotFoundException("Customer 1 not found"));

        assertThatThrownBy(() -> accountService.open(new AccountRequest(1L, AccountType.CHECKING, Set.of(1L))))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(accountRepository, never()).save(any());
    }

    @Test
    void anIbanCollisionAtInsertIsRetriedWithANewIban() { 
        when(branchService.findBranch(1L)).thenReturn(branch(1)); 
        when(customerService.findCustomer(1L)).thenReturn(maria); 
        when(ibanGenerator.generate(any(), any())).thenReturn("BG00COLLISION", "BG00NEW"); 
        when(accountRepository.existsByIban("BG00COLLISION")).thenReturn(false, true); 
        when(accountRepository.saveAndFlush(any())) 
                .thenThrow(new DataIntegrityViolationException("duplicate IBAN")) 
                .thenAnswer(invocation -> invocation.getArgument(0)); 

        AccountResponse response = accountService.open(new AccountRequest(1L, AccountType.CHECKING, Set.of(1L))); 

        assertThat(response.iban()).isEqualTo("BG00NEW"); 
        verify(accountRepository, org.mockito.Mockito.times(2)).saveAndFlush(any()); 
    } //update

    @Test
    void aCustomerCantBeAddedTwice() {
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account(10, "0.00", maria))); 
        when(customerService.findCustomer(1L)).thenReturn(maria);

        assertThatThrownBy(() -> accountService.addHolder(10L, 1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void noHolderCanBeAddedToAClosedAccount() {
        Account account = account(10, "0.00", maria);
        account.setStatus(AccountStatus.CLOSED);
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account)); 

        assertThatThrownBy(() -> accountService.addHolder(10L, 2L)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void theLastHolderCantBeRemoved() {
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account(10, "0.00", maria))); 

        assertThatThrownBy(() -> accountService.removeHolder(10L, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("An account needs at least one holder");
    }

    @Test
    void removingAHolderBlocksTheirCardsForThatAccount() {
        Account account = account(10, "0.00", maria, ivan);
        Card ivansCard = card(5, account, ivan, "200.00");
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account)); 
        when(cardRepository.findByAccountIdAndHolderId(10L, 2L)).thenReturn(List.of(ivansCard));

        AccountResponse response = accountService.removeHolder(10L, 2L);

        assertThat(response.holders()).extracting("id").containsExactly(1L);
        assertThat(ivansCard.getStatus()).isEqualTo(CardStatus.BLOCKED);
        verify(cardRepository).save(ivansCard);
    }

    @Test
    void someoneWhoIsntAHolderCantBeRemoved() {
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account(10, "0.00", maria, ivan)));

        assertThatThrownBy(() -> accountService.removeHolder(10L, 3L)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void onlyAnEmptyAccountCanBeClosed() {
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account(10, "0.01", maria))); 

        assertThatThrownBy(() -> accountService.changeStatus(10L, AccountStatus.CLOSED))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Only an account with a balance of 0 can be closed");
    }

    @Test
    void closingAnAccountBlocksAllItsCards() {
        Account account = account(10, "0.00", maria, ivan);
        Card first = card(5, account, maria, "200.00");
        Card second = card(6, account, ivan, "200.00");
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account));
        when(cardRepository.findByAccountId(10L)).thenReturn(List.of(first, second));

        assertThat(accountService.changeStatus(10L, AccountStatus.CLOSED).status()).isEqualTo(AccountStatus.CLOSED);
        assertThat(List.of(first, second)).extracting(Card::getStatus).containsOnly(CardStatus.BLOCKED);
    }

    @Test
    void aClosedAccountCantBeReopened() {
        Account account = account(10, "0.00", maria);
        account.setStatus(AccountStatus.CLOSED);
        when(accountRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.changeStatus(10L, AccountStatus.ACTIVE))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void aFrozenAccountIsNotActive() {
        Account account = account(10, "100.00", maria);
        account.setStatus(AccountStatus.FROZEN);
        when(accountRepository.findById(10L)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> accountService.findActiveAccount(10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Account 10 is FROZEN");
    }

    @Test
    void aStatementTakesItsOpeningBalanceFromBeforeThePeriodAndItsClosingBalanceFromTheLastLine() {
        LocalDateTime from = TODAY.minusDays(30).atStartOfDay();
        LocalDateTime to = TODAY.plusDays(1).atStartOfDay();
        when(accountRepository.findById(10L)).thenReturn(Optional.of(account(10, "130.00", maria)));
        when(transactionRepository.findFirstByAccountIdAndCreatedAtBeforeOrderByCreatedAtDescIdDesc(10L, from))
                .thenReturn(Optional.of(transaction("100.00")));
        when(transactionRepository.findStatement(10L, from, to))
                .thenReturn(List.of(transaction("150.00"), transaction("130.00")));

        StatementResponse statement = accountService.getStatement(10L, TODAY.minusDays(30), TODAY);

        assertThat(statement.openingBalance()).isEqualByComparingTo("100.00");
        assertThat(statement.closingBalance()).isEqualByComparingTo("130.00");
        assertThat(statement.transactions()).hasSize(2);
        assertThat(statement.from()).isEqualTo(TODAY.minusDays(30));
        assertThat(statement.to()).isEqualTo(TODAY);
    }

    @Test
    void aStatementWithoutTransactionsClosesWithItsOpeningBalance() {
        LocalDateTime from = TODAY.minusDays(30).atStartOfDay();
        LocalDateTime to = TODAY.plusDays(1).atStartOfDay();
        when(accountRepository.findById(10L)).thenReturn(Optional.of(account(10, "0.00", maria)));
        when(transactionRepository.findFirstByAccountIdAndCreatedAtBeforeOrderByCreatedAtDescIdDesc(10L, from))
                .thenReturn(Optional.empty());
        when(transactionRepository.findStatement(10L, from, to)).thenReturn(List.of());

        StatementResponse statement = accountService.getStatement(10L, TODAY.minusDays(30), TODAY);

        assertThat(statement.openingBalance()).isEqualByComparingTo("0");
        assertThat(statement.closingBalance()).isEqualByComparingTo("0");
    }

    @Test
    void aStatementPeriodCantEndBeforeItStarts() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(account(10, "0.00", maria)));

        assertThatThrownBy(() -> accountService.getStatement(10L, TODAY, TODAY.minusDays(1)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("The start of the period must not be after its end");
    }

    @Test
    void aOneDayStatementIsAllowed() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(account(10, "0.00", maria)));

        assertThat(accountService.getStatement(10L, TODAY, TODAY).to()).isEqualTo(TODAY);
    }

    @Test
    void statementDatesFarOutsideTheCalendarAreRejectedInsteadOfCrashing() {
        when(accountRepository.findById(10L)).thenReturn(Optional.of(account(10, "0.00", maria)));

        assertThatThrownBy(() -> accountService.getStatement(10L, TODAY, LocalDate.MAX))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Statement dates must be between 1900-01-01 and 9999-12-31");
    }

    @Test
    void dormantAccountsAreLookedUpFromTheGivenNumberOfDaysAgo() {
        when(accountRepository.findDormantSince(NOW.minusDays(180))).thenReturn(List.of(account(10, "5.00", maria)));

        assertThat(accountService.getDormant(180)).extracting(AccountResponse::id).containsExactly(10L);
    }

    @Test
    void dormantDaysMustBePositive() {
        assertThatThrownBy(() -> accountService.getDormant(0)).isInstanceOf(BusinessRuleException.class);
    }

    private static Transaction transaction(String balanceAfter) {
        return Transaction.builder()
                .type(TransactionType.DEPOSIT).amount(BigDecimal.TEN).balanceAfter(new BigDecimal(balanceAfter))
                .account(Account.builder().id(10L).build()).createdAt(NOW)
                .build();
    }

}
