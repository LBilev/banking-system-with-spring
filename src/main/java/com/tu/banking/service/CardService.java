package com.tu.banking.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.random.RandomGenerator;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.banking.dto.request.CardRequest;
import com.tu.banking.dto.response.CardResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.exception.ResourceNotFoundException;
import com.tu.banking.mapper.CardMapper;
import com.tu.banking.misc.BankingConstants.Defaults;
import com.tu.banking.misc.BankingConstants.ExceptionMessages;
import com.tu.banking.model.Account;
import com.tu.banking.model.Card;
import com.tu.banking.model.Customer;
import com.tu.banking.model.enums.CardStatus;
import com.tu.banking.repository.CardRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class CardService {

    private static final int LAST_FOUR_DIGITS_BOUND = 10_000;

    private final CardRepository cardRepository;
    private final AccountService accountService;
    private final CustomerService customerService;
    private final CardMapper cardMapper;
    private final RandomGenerator random;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Page<CardResponse> getAll(Pageable pageable) {
        return cardRepository.findAll(pageable).map(cardMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public CardResponse getById(Long id) {
        return cardMapper.toResponse(findCard(id));
    }

    public CardResponse issue(CardRequest request) {
        Account account = accountService.findActiveAccount(request.accountId());
        Customer holder = customerService.findCustomer(request.holderId());
        if (account.getHolders().stream().noneMatch(customer -> customer.getId().equals(holder.getId()))) {
            throw new BusinessRuleException(ExceptionMessages.CARD_HOLDER_NOT_ACCOUNT_HOLDER);
        }
        Card card = cardMapper.toEntity(request);
        card.setAccount(account);
        card.setHolder(holder);
        card.setMaskedNumber(Defaults.MASKED_CARD_PREFIX + "%04d".formatted(random.nextInt(LAST_FOUR_DIGITS_BOUND)));
        card.setExpiresAt(LocalDate.now(clock).plusYears(Defaults.CARD_VALIDITY_YEARS));
        return cardMapper.toResponse(cardRepository.save(card));
    }

    public CardResponse block(Long id) {
        Card card = findCard(id);
        card.setStatus(CardStatus.BLOCKED);
        return cardMapper.toResponse(cardRepository.save(card));
    }

    @Transactional(readOnly = true)
    public Card findCard(Long id) {
        return cardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ExceptionMessages.CARD_NOT_FOUND.formatted(id)));
    }

}
