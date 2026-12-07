package com.tu.banking.controller;

import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import com.tu.banking.dto.request.CustomerRequest;
import com.tu.banking.dto.response.AccountResponse;
import com.tu.banking.dto.response.CustomerResponse;
import com.tu.banking.service.AccountService;
import com.tu.banking.service.CustomerService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "People who hold accounts, alone or jointly")
public class CustomerController {

    private final CustomerService customerService;
    private final AccountService accountService;

    @GetMapping
    @Operation(summary = "List customers that aren't deleted, one page at a time")
    public PagedModel<CustomerResponse> getAll(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(customerService.getAll(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a customer")
    @ApiResponse(responseCode = "404", description = "Customer not found or deleted",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CustomerResponse getById(@PathVariable Long id) {
        return customerService.getById(id);
    }

    @GetMapping("/{id}/accounts")
    @Operation(summary = "List every account the customer holds, including joint ones")
    @ApiResponse(responseCode = "404", description = "Customer not found or deleted",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<AccountResponse> getAccounts(@PathVariable Long id) {
        return accountService.getByCustomer(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a customer")
    @ApiResponse(responseCode = "400", description = "Invalid fields",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "National ID, email or phone number already in use",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "The customer is younger than 18",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request) {
        return customerService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a customer")
    @ApiResponse(responseCode = "400", description = "Invalid fields",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Customer not found or deleted",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "National ID, email or phone number already in use",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "The customer is younger than 18",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CustomerResponse update(@PathVariable Long id, @Valid @RequestBody CustomerRequest request) {
        return customerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a customer (soft delete) whose accounts are all closed")
    @ApiResponse(responseCode = "404", description = "Customer not found or already deleted",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The customer still holds an account that isn't closed",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public void delete(@PathVariable Long id) {
        customerService.delete(id);
    }

}
