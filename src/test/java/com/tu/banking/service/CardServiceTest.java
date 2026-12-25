package com.tu.banking.service;

import static com.tu.banking.service.ServiceTestData.CLOCK;
import static com.tu.banking.service.ServiceTestData.TODAY;
import static com.tu.banking.service.ServiceTestData.account;
import static com.tu.banking.service.ServiceTestData.card;
import static com.tu.banking.service.ServiceTestData.customer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.random.RandomGenerator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.banking.dto.request.CardRequest;
import com.tu.banking.dto.response.CardResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.mapper.CardMapper;
import com.tu.banking.model.Account;
import com.tu.banking.model.Card;
import com.tu.banking.model.Customer;
import com.tu.banking.model.enums.CardStatus;
import com.tu.banking.repository.CardRepository;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private CustomerService customerService;

    @Mock
    private RandomGenerator random;

    private CardService cardService;

    private final Customer maria = customer(1);
    private final Customer ivan = customer(2);

    @BeforeEach
    void setUp() {
        cardService = new CardService(cardRepository, accountService, customerService,
                Mappers.getMapper(CardMapper.class), random, CLOCK);
    }

    @Test
    void aCardIsIssuedWithAMaskedNumberAndExpiresInFourYears() {
        Account account = account(10, "0.00", maria);
        when(accountService.lockActiveAccount(10L)).thenReturn(account); 
        when(customerService.findCustomer(1L)).thenReturn(maria);
        when(random.nextInt(10_000)).thenReturn(482);
        when(cardRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        CardResponse card = cardService.issue(new CardRequest(10L, 1L, new BigDecimal("300.00")));

        assertThat(card.maskedNumber()).isEqualTo("**** **** **** 0482");
        assertThat(card.expiresAt()).isEqualTo(TODAY.plusYears(4));
        assertThat(card.dailyLimit()).isEqualByComparingTo("300.00");
        assertThat(card.status()).isEqualTo(CardStatus.ACTIVE);
        assertThat(card.accountId()).isEqualTo(10L);
        assertThat(card.holderId()).isEqualTo(1L);
    }

    @Test
    void aCardCanOnlyBeIssuedToAHolderOfTheAccount() {
        when(accountService.lockActiveAccount(10L)).thenReturn(account(10, "0.00", maria)); 
        when(customerService.findCustomer(2L)).thenReturn(ivan);

        assertThatThrownBy(() -> cardService.issue(new CardRequest(10L, 2L, new BigDecimal("300.00"))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("A card can only be issued to one of the account's holders");
        verify(cardRepository, never()).save(any());
    }

    @Test
    void blockingACardChangesItsStatus() {
        Card card = card(5, account(10, "0.00", maria), maria, "200.00");
        when(cardRepository.findById(5L)).thenReturn(Optional.of(card));
        when(cardRepository.save(card)).thenReturn(card);

        assertThat(cardService.block(5L).status()).isEqualTo(CardStatus.BLOCKED);
    }

}
