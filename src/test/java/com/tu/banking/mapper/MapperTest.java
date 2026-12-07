package com.tu.banking.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.tu.banking.dto.request.AccountRequest;
import com.tu.banking.dto.request.CustomerRequest;
import com.tu.banking.dto.response.AccountResponse;
import com.tu.banking.dto.response.HolderSummary;
import com.tu.banking.dto.response.TransactionResponse;
import com.tu.banking.model.Account;
import com.tu.banking.model.Branch;
import com.tu.banking.model.Customer;
import com.tu.banking.model.Transaction;
import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.model.enums.AccountType;
import com.tu.banking.model.enums.TransactionType;

class MapperTest {

    private final AccountMapper accountMapper = Mappers.getMapper(AccountMapper.class);
    private final CustomerMapper customerMapper = Mappers.getMapper(CustomerMapper.class);
    private final TransactionMapper transactionMapper = Mappers.getMapper(TransactionMapper.class);

    @Test
    void anAccountResponseHasTheBranchAndTheHoldersSortedById() {
        Customer ivan = Customer.builder().id(7L).firstName("Ivan").lastName("Petrov").build();
        Customer maria = Customer.builder().id(3L).firstName("Maria").lastName("Petrova").build();
        Account account = Account.builder()
                .id(1L).iban("BG00TEST00000000000001").type(AccountType.CHECKING).balance(new BigDecimal("12.50"))
                .branch(Branch.builder().id(5L).code("SOF01").build())
                .holders(Set.of(ivan, maria))
                .build();

        AccountResponse response = accountMapper.toResponse(account);

        assertThat(response.branchId()).isEqualTo(5L);
        assertThat(response.branchCode()).isEqualTo("SOF01");
        assertThat(response.balance()).isEqualByComparingTo("12.50");
        assertThat(response.holders()).containsExactly(
                new HolderSummary(3L, "Maria", "Petrova"),
                new HolderSummary(7L, "Ivan", "Petrov"));
    }

    @Test
    void aNewAccountTakesOnlyItsTypeFromTheRequest() {
        Account account = accountMapper.toEntity(new AccountRequest(5L, AccountType.SAVINGS, Set.of(3L)));

        assertThat(account.getType()).isEqualTo(AccountType.SAVINGS);
        assertThat(account.getId()).isNull();
        assertThat(account.getIban()).isNull();
        assertThat(account.getBalance()).isEqualByComparingTo("0");
        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(account.getCurrency()).isEqualTo("EUR");
        assertThat(account.getBranch()).isNull();
        assertThat(account.getHolders()).isEmpty();
    }

    @Test
    void updatingACustomerKeepsItsIdAndDeletedFlag() {
        Customer customer = Customer.builder().id(3L).firstName("Maria").isDeleted(true).build();
        CustomerRequest request = new CustomerRequest("Mariya", "Ivanova", "0000000001", "mariya@example.com",
                null, LocalDate.of(1990, 1, 1));

        customerMapper.updateEntity(customer, request);

        assertThat(customer.getFirstName()).isEqualTo("Mariya");
        assertThat(customer.getEmail()).isEqualTo("mariya@example.com");
        assertThat(customer.getId()).isEqualTo(3L);
        assertThat(customer.isDeleted()).isTrue();
    }

    @Test
    void aTransactionWithoutACardHasNoCardId() {
        Transaction transaction = Transaction.builder()
                .id(9L).type(TransactionType.DEPOSIT).amount(new BigDecimal("100.00"))
                .account(Account.builder().id(1L).build())
                .build();

        TransactionResponse response = transactionMapper.toResponse(transaction);

        assertThat(response.accountId()).isEqualTo(1L);
        assertThat(response.cardId()).isNull();
    }

}
