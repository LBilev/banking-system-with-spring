package com.tu.banking.service;

import static com.tu.banking.service.ServiceTestData.CLOCK;
import static com.tu.banking.service.ServiceTestData.NOW;
import static com.tu.banking.service.ServiceTestData.TODAY;
import static com.tu.banking.service.ServiceTestData.account;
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.banking.dto.request.DepositRequest;
import com.tu.banking.dto.request.TransferRequest;
import com.tu.banking.dto.request.WithdrawalRequest;
import com.tu.banking.dto.response.TransactionResponse;
import com.tu.banking.dto.response.TransferResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.mapper.TransactionMapper;
import com.tu.banking.model.Account;
import com.tu.banking.model.Card;
import com.tu.banking.model.Customer;
import com.tu.banking.model.enums.CardStatus;
import com.tu.banking.model.enums.TransactionType;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.TransactionRepository;
import com.tu.banking.repository.TransferReceiptRepository; 

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private CardService cardService;

    @Mock
    private TransferReceiptRepository transferReceiptRepository; 

    private TransactionService transactionService;

    private final Customer maria = customer(1);

    @BeforeEach
    void setUp() {
        transactionService = new TransactionService(transactionRepository, accountRepository, accountService, 
                cardService, Mappers.getMapper(TransactionMapper.class), transferReceiptRepository, CLOCK); 
        lenient().when(transactionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void aDepositIncreasesTheBalanceAndRecordsIt() {
        Account account = active(account(10, "100.00", maria));

        TransactionResponse deposit = transactionService.deposit(10L, new DepositRequest(new BigDecimal("50.25"), "Salary"));

        assertThat(account.getBalance()).isEqualByComparingTo("150.25");
        assertThat(deposit.type()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(deposit.balanceAfter()).isEqualByComparingTo("150.25");
        assertThat(deposit.createdAt()).isEqualTo(NOW);
        verify(accountRepository).save(account);
    }

    @Test
    void aDepositCantPushTheBalanceOverTheMaximum() {
        Account account = active(account(10, "99999999999999999.00", maria));

        assertThatThrownBy(() -> transactionService.deposit(10L, new DepositRequest(new BigDecimal("1.00"), null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("The balance can't be more than 99999999999999999.99");
        assertThat(account.getBalance()).isEqualByComparingTo("99999999999999999.00");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void aDepositUpToTheMaximumIsAllowed() {
        Account account = active(account(10, "99999999999999999.00", maria));

        transactionService.deposit(10L, new DepositRequest(new BigDecimal("0.99"), null));

        assertThat(account.getBalance()).isEqualByComparingTo("99999999999999999.99");
    }

    @Test
    void aTransferCantPushTheReceivingBalanceOverTheMaximum() {
        Account from = active(account(10, "500.00", maria));
        active(account(20, "99999999999999999.99", customer(2)));

        assertThatThrownBy(() -> transactionService.transfer(new TransferRequest(10L, 20L, BigDecimal.TEN, null)))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(from.getBalance()).isEqualByComparingTo("500.00");
    }

    @Test
    void aWithdrawalCanTakeTheWholeBalance() {
        Account account = active(account(10, "100.00", maria));

        transactionService.withdraw(10L, withdrawal("100.00", null));

        assertThat(account.getBalance()).isEqualByComparingTo("0");
    }

    @Test
    void aWithdrawalCantTakeMoreThanTheBalance() {
        Account account = active(account(10, "100.00", maria));

        assertThatThrownBy(() -> transactionService.withdraw(10L, withdrawal("100.01", null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Insufficient funds: the balance is 100.00");
        assertThat(account.getBalance()).isEqualByComparingTo("100.00");
        verify(accountRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void aTransferMovesTheMoneyAndRecordsBothSidesUnderOneReference() {
        Account from = active(account(10, "500.00", maria));
        Account to = active(account(20, "20.00", customer(2)));

        TransferResponse transfer = transactionService.transfer(new TransferRequest(10L, 20L, new BigDecimal("300.00"), "Rent"));

        assertThat(from.getBalance()).isEqualByComparingTo("200.00");
        assertThat(to.getBalance()).isEqualByComparingTo("320.00");
        assertThat(transfer.outgoing().type()).isEqualTo(TransactionType.TRANSFER_OUT);
        assertThat(transfer.outgoing().balanceAfter()).isEqualByComparingTo("200.00");
        assertThat(transfer.incoming().type()).isEqualTo(TransactionType.TRANSFER_IN);
        assertThat(transfer.incoming().balanceAfter()).isEqualByComparingTo("320.00");
        assertThat(transfer.outgoing().reference())
                .isEqualTo(transfer.incoming().reference())
                .isEqualTo(transfer.reference());
    }

    @Test
    void aTransferWithoutEnoughMoneyChangesNothing() {
        Account from = active(account(10, "100.00", maria));
        Account to = active(account(20, "20.00", customer(2)));

        assertThatThrownBy(() -> transactionService.transfer(new TransferRequest(10L, 20L, new BigDecimal("5000.00"), null)))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(from.getBalance()).isEqualByComparingTo("100.00");
        assertThat(to.getBalance()).isEqualByComparingTo("20.00");
        verify(accountRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void anAccountCantTransferToItself() {
        assertThatThrownBy(() -> transactionService.transfer(new TransferRequest(10L, 10L, BigDecimal.TEN, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Can't transfer to the same account");
    }

    @Test
    void aTransferBetweenCurrenciesIsRejected() {
        active(account(10, "100.00", maria));
        Account dollars = active(account(20, "0.00", customer(2)));
        dollars.setCurrency("USD");

        assertThatThrownBy(() -> transactionService.transfer(new TransferRequest(10L, 20L, BigDecimal.TEN, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Can't transfer between EUR and USD accounts");
    }

    @Test
    void aCardWithdrawalWithinTheDailyLimitIsRecordedWithTheCard() {
        Account account = active(account(10, "1000.00", maria));
        cardWith(account, "200.00", "150.00");

        TransactionResponse withdrawal = transactionService.withdraw(10L, withdrawal("50.00", 5L));

        assertThat(withdrawal.cardId()).isEqualTo(5L);
        assertThat(account.getBalance()).isEqualByComparingTo("950.00");
    }

    @Test
    void aCardWithdrawalOverTheDailyLimitIsRejected() {
        Account account = active(account(10, "1000.00", maria));
        cardWith(account, "200.00", "150.00");

        assertThatThrownBy(() -> transactionService.withdraw(10L, withdrawal("50.01", 5L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("This withdrawal would exceed the card's daily limit of 200.00; 150.00 has already been withdrawn today");
        assertThat(account.getBalance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void aBlockedCardCantWithdraw() {
        Account account = active(account(10, "1000.00", maria));
        Card card = card(5, account, maria, "200.00");
        card.setStatus(CardStatus.BLOCKED);
        when(cardService.findCard(5L)).thenReturn(card);

        assertThatThrownBy(() -> transactionService.withdraw(10L, withdrawal("10.00", 5L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Card 5 is blocked");
    }

    @Test
    void anExpiredCardCantWithdraw() {
        Account account = active(account(10, "1000.00", maria));
        Card card = card(5, account, maria, "200.00");
        card.setExpiresAt(TODAY.minusDays(1));
        when(cardService.findCard(5L)).thenReturn(card);

        assertThatThrownBy(() -> transactionService.withdraw(10L, withdrawal("10.00", 5L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageStartingWith("Card 5 expired on");
    }

    @Test
    void aCardOfAnotherAccountCantBeUsed() {
        active(account(10, "1000.00", maria));
        when(cardService.findCard(5L)).thenReturn(card(5, account(20, "0.00", maria), maria, "200.00"));

        assertThatThrownBy(() -> transactionService.withdraw(10L, withdrawal("10.00", 5L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Card 5 doesn't belong to account 10");
    }

    @Test
    void aFrozenAccountRejectsDeposits() {
        when(accountService.findActiveAccount(10L)).thenThrow(new BusinessRuleException("Account 10 is FROZEN"));

        assertThatThrownBy(() -> transactionService.deposit(10L, new DepositRequest(BigDecimal.TEN, null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(transactionRepository, never()).save(any());
    }

    private Account active(Account account) {
        when(accountService.findActiveAccount(account.getId())).thenReturn(account);
        return account;
    }

    private void cardWith(Account account, String dailyLimit, String withdrawnToday) {
        when(cardService.findCard(5L)).thenReturn(card(5, account, maria, dailyLimit));
        when(transactionRepository.sumCardWithdrawalsSince(5L, TODAY.atStartOfDay()))
                .thenReturn(new BigDecimal(withdrawnToday));
    }

    private static WithdrawalRequest withdrawal(String amount, Long cardId) {
        return new WithdrawalRequest(new BigDecimal(amount), null, cardId);
    }

}
