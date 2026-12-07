package com.tu.banking.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.banking.dto.request.CustomerRequest;
import com.tu.banking.dto.response.CustomerResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.exception.ConflictException;
import com.tu.banking.exception.ResourceNotFoundException;
import com.tu.banking.mapper.CustomerMapper;
import com.tu.banking.misc.BankingConstants.Defaults;
import com.tu.banking.misc.BankingConstants.ExceptionMessages;
import com.tu.banking.model.Customer;
import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final CustomerMapper customerMapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Page<CustomerResponse> getAll(Pageable pageable) {
        return customerRepository.findByIsDeletedFalse(pageable).map(customerMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getById(Long id) {
        return customerMapper.toResponse(findCustomer(id));
    }

    public CustomerResponse create(CustomerRequest request) {
        CustomerRequest normalized = normalize(request);
        requireAdult(normalized.dateOfBirth());
        Optional<Customer> former = customerRepository.findByNationalId(normalized.nationalId())
                .filter(Customer::isDeleted);
        requireUnique(normalized, former.map(Customer::getId).orElse(null));

        if (former.isPresent()) {
            Customer customer = former.get();
            customerMapper.updateEntity(customer, normalized);
            customer.setDeleted(false);
            return customerMapper.toResponse(customerRepository.save(customer));
        }
        return customerMapper.toResponse(customerRepository.save(customerMapper.toEntity(normalized)));
    }

    public CustomerResponse update(Long id, CustomerRequest request) {
        CustomerRequest normalized = normalize(request);
        Customer customer = findCustomer(id);
        requireAdult(normalized.dateOfBirth());
        requireUnique(normalized, id);
        customerMapper.updateEntity(customer, normalized);
        return customerMapper.toResponse(customerRepository.save(customer));
    }

    public void delete(Long id) {
        Customer customer = findCustomer(id);
        if (accountRepository.existsByHoldersIdAndStatusNot(id, AccountStatus.CLOSED)) {
            throw new ConflictException(ExceptionMessages.CUSTOMER_HAS_OPEN_ACCOUNTS);
        }
        customer.setDeleted(true);
        customerRepository.save(customer);
    }

    @Transactional(readOnly = true)
    public Customer findCustomer(Long id) {
        return customerRepository.findById(id)
                .filter(customer -> !customer.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException(ExceptionMessages.CUSTOMER_NOT_FOUND.formatted(id)));
    }

    private void requireUnique(CustomerRequest request, Long ownId) {
        if (belongsToAnother(customerRepository.findByNationalId(request.nationalId()), ownId)) {
            throw new ConflictException(ExceptionMessages.CUSTOMER_NATIONAL_ID_IN_USE);
        }
        if (belongsToAnother(customerRepository.findByEmail(request.email()), ownId)) {
            throw new ConflictException(ExceptionMessages.CUSTOMER_EMAIL_IN_USE);
        }
        if (request.phoneNumber() != null
                && belongsToAnother(customerRepository.findByPhoneNumber(request.phoneNumber()), ownId)) {
            throw new ConflictException(ExceptionMessages.CUSTOMER_PHONE_NUMBER_IN_USE);
        }
    }

    private static boolean belongsToAnother(Optional<Customer> match, Long ownId) {
        return match.filter(customer -> !customer.getId().equals(ownId)).isPresent();
    }

    private static CustomerRequest normalize(CustomerRequest request) {
        return new CustomerRequest(request.firstName(), request.lastName(), request.nationalId(),
                request.email().trim().toLowerCase(Locale.ROOT), request.phoneNumber(), request.dateOfBirth());
    }

    private void requireAdult(LocalDate dateOfBirth) {
        if (dateOfBirth.plusYears(Defaults.MIN_CUSTOMER_AGE).isAfter(LocalDate.now(clock))) {
            throw new BusinessRuleException(ExceptionMessages.CUSTOMER_UNDERAGE.formatted(Defaults.MIN_CUSTOMER_AGE));
        }
    }

}
