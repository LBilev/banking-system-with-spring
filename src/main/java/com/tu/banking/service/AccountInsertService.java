package com.tu.banking.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.tu.banking.dto.response.AccountResponse;
import com.tu.banking.mapper.AccountMapper;
import com.tu.banking.model.Account;
import com.tu.banking.repository.AccountRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AccountInsertService {

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;

    // Each attempt gets its own transaction so a failed insert can be retried.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AccountResponse insert(Account account) {
        return accountMapper.toResponse(accountRepository.saveAndFlush(account));
    }
}
