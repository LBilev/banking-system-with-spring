package com.tu.banking.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tu.banking.dto.response.CustomerResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.exception.ResourceNotFoundException;
import com.tu.banking.service.AccountService;
import com.tu.banking.service.CustomerService;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    private static final String VALID_CUSTOMER = """
            { "firstName": "Maria", "lastName": "Petrova", "nationalId": "0000000001",
              "email": "maria@example.com", "phoneNumber": "+359888123456", "dateOfBirth": "1990-01-01" }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private AccountService accountService;

    @Test
    void createReturns201AndTheCustomer() throws Exception {
        when(customerService.create(any())).thenReturn(new CustomerResponse(1L, "Maria", "Petrova", "0000000001",
                "maria@example.com", "+359888123456", LocalDate.of(1990, 1, 1)));

        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(VALID_CUSTOMER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.dateOfBirth").value("1990-01-01"));
    }

    @Test
    void createListsEveryInvalidField() throws Exception {
        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content("""
                        { "firstName": "M", "lastName": "Petrova", "nationalId": "12345",
                          "email": "not-an-email", "phoneNumber": "0888123456" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").value("First name must be between 2 and 50 characters"))
                .andExpect(jsonPath("$.errors.nationalId").value("National ID must be exactly 10 digits"))
                .andExpect(jsonPath("$.errors.email").value("Email should be valid"))
                .andExpect(jsonPath("$.errors.phoneNumber").value("Phone number must be in the format +359888123456"))
                .andExpect(jsonPath("$.errors.dateOfBirth").value("Date of birth is required"));
        verifyNoInteractions(customerService);
    }

    @Test
    void anUnderageCustomerIs422() throws Exception {
        when(customerService.create(any())).thenThrow(new BusinessRuleException("Customer must be at least 18 years old"));

        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(VALID_CUSTOMER))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Customer must be at least 18 years old"));
    }

    @Test
    void theAccountsOfADeletedCustomerAre404() throws Exception {
        when(accountService.getByCustomer(1L)).thenThrow(new ResourceNotFoundException("Customer 1 not found"));

        mockMvc.perform(get("/api/customers/1/accounts"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Customer 1 not found"));
    }

    @Test
    void anIdThatIsntANumberIs400() throws Exception {
        mockMvc.perform(get("/api/customers/abc")).andExpect(status().isBadRequest());
        verifyNoInteractions(customerService);
    }

}
