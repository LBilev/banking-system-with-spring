package com.tu.banking.service;

import static com.tu.banking.service.ServiceTestData.CLOCK;
import static com.tu.banking.service.ServiceTestData.TODAY;
import static com.tu.banking.service.ServiceTestData.customer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.banking.dto.request.CustomerRequest;
import com.tu.banking.dto.response.CustomerResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.exception.ConflictException;
import com.tu.banking.exception.ResourceNotFoundException;
import com.tu.banking.mapper.CustomerMapper;
import com.tu.banking.model.Customer;
import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.CustomerRepository;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private AccountRepository accountRepository;

    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository, accountRepository,
                Mappers.getMapper(CustomerMapper.class), CLOCK);
    }

    @Test
    void aCustomerYoungerThan18IsRejected() {
        CustomerRequest request = request("+359888123456", TODAY.minusYears(18).plusDays(1));

        assertThatThrownBy(() -> customerService.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Customer must be at least 18 years old");
        verify(customerRepository, never()).save(any());
    }

    @Test
    void aCustomerWhoTurns18TodayIsAccepted() {
        when(customerRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(customerService.create(request("+359888123456", TODAY.minusYears(18))).firstName())
                .isEqualTo("Maria");
    }

    @Test
    void createRejectsANationalIdThatIsAlreadyUsed() {
        when(customerRepository.findByNationalId("0000000001")).thenReturn(Optional.of(customer(9)));

        assertThatThrownBy(() -> customerService.create(request(null, LocalDate.of(1990, 1, 1))))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Customer national ID is already in use");
    }

    @Test
    void createRejectsAnEmailThatIsAlreadyUsed() {
        when(customerRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(customer(9)));

        assertThatThrownBy(() -> customerService.create(request(null, LocalDate.of(1990, 1, 1))))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Customer email is already in use");
    }

    @Test
    void createRejectsAPhoneNumberThatIsAlreadyUsed() {
        when(customerRepository.findByPhoneNumber("+359888123456")).thenReturn(Optional.of(customer(9)));

        assertThatThrownBy(() -> customerService.create(request("+359888123456", LocalDate.of(1990, 1, 1))))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Customer phone number is already in use");
    }

    @Test
    void customersWithoutAPhoneNumberDontClashWithEachOther() {
        when(customerRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        customerService.create(request(null, LocalDate.of(1990, 1, 1)));

        verify(customerRepository, never()).findByPhoneNumber(anyString());
    }

    @Test
    void anEmailIsStoredInLowerCaseSoCaseVariantsClash() {
        when(customerRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(customer(9)));
        CustomerRequest request = new CustomerRequest("Maria", "Petrova", "0000000001", " Maria@Example.COM ",
                null, LocalDate.of(1990, 1, 1));

        assertThatThrownBy(() -> customerService.create(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Customer email is already in use");
    }

    @Test
    void aNewCustomersEmailIsSavedInLowerCase() {
        when(customerRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CustomerRequest request = new CustomerRequest("Maria", "Petrova", "0000000001", "Maria@Example.com",
                null, LocalDate.of(1990, 1, 1));

        assertThat(customerService.create(request).email()).isEqualTo("maria@example.com");
    }

    @Test
    void aDeletedCustomerWhoRegistersAgainIsRestored() {
        Customer former = customer(1);
        former.setDeleted(true);
        when(customerRepository.findByNationalId("0000000001")).thenReturn(Optional.of(former));
        when(customerRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(former));
        when(customerRepository.save(former)).thenReturn(former);

        CustomerResponse response = customerService.create(request(null, LocalDate.of(1990, 1, 1)));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(former.isDeleted()).isFalse();
        assertThat(former.getFirstName()).isEqualTo("Maria");
    }

    @Test
    void aCustomerCanKeepTheirOwnEmailWhenUpdating() {
        Customer customer = customer(1);
        customer.setEmail("maria@example.com");
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerRepository.findByEmail("maria@example.com")).thenReturn(Optional.of(customer));
        when(customerRepository.save(customer)).thenReturn(customer);

        assertThat(customerService.update(1L, request(null, LocalDate.of(1990, 1, 1))).email())
                .isEqualTo("maria@example.com");
    }

    @Test
    void aCustomerWithAnAccountThatIsntClosedCantBeDeleted() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer(1)));
        when(accountRepository.existsByHoldersIdAndStatusNot(1L, AccountStatus.CLOSED)).thenReturn(true);

        assertThatThrownBy(() -> customerService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(customerRepository, never()).save(any());
    }

    @Test
    void deletingACustomerOnlyMarksThemAsDeleted() {
        Customer customer = customer(1);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

        customerService.delete(1L);

        assertThat(customer.isDeleted()).isTrue();
        verify(customerRepository).save(customer);
        verify(customerRepository, never()).delete(any());
    }

    @Test
    void aSoftDeletedCustomerIsNotFound() {
        Customer customer = customer(1);
        customer.setDeleted(true);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> customerService.findCustomer(1L)).isInstanceOf(ResourceNotFoundException.class);
    }

    private static CustomerRequest request(String phoneNumber, LocalDate dateOfBirth) {
        return new CustomerRequest("Maria", "Petrova", "0000000001", "maria@example.com", phoneNumber, dateOfBirth);
    }

}
