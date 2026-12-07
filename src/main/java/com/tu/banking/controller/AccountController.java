package com.tu.banking.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import com.tu.banking.dto.request.AccountRequest;
import com.tu.banking.dto.request.AccountStatusRequest;
import com.tu.banking.dto.request.DepositRequest;
import com.tu.banking.dto.request.WithdrawalRequest;
import com.tu.banking.dto.response.AccountResponse;
import com.tu.banking.dto.response.StatementResponse;
import com.tu.banking.dto.response.TransactionResponse;
import com.tu.banking.service.AccountService;
import com.tu.banking.service.TransactionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Tag(name = "Accounts", description = "Accounts, their holders, statements, deposits and withdrawals")
public class AccountController {

    private final AccountService accountService;
    private final TransactionService transactionService;

    @GetMapping
    @Operation(summary = "List accounts, one page at a time")
    public PagedModel<AccountResponse> getAll(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(accountService.getAll(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an account with its holders")
    @ApiResponse(responseCode = "404", description = "Account not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public AccountResponse getById(@PathVariable Long id) {
        return accountService.getById(id);
    }

    @GetMapping("/dormant")
    @Operation(summary = "List active accounts with no transaction in the last N days, oldest first")
    @ApiResponse(responseCode = "422", description = "Days is less than 1",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<AccountResponse> getDormant(
            @Parameter(description = "How many days without activity make an account dormant")
            @RequestParam(defaultValue = "180") int days) {
        return accountService.getDormant(days);
    }

    @GetMapping("/{id}/statement")
    @Operation(summary = "Get the account's transactions in a period, with its opening and closing balance")
    @ApiResponse(responseCode = "404", description = "Account not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "The period ends before it starts",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public StatementResponse getStatement(
            @PathVariable Long id,
            @Parameter(description = "First day of the period, e.g. 2026-11-01")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day of the period, included, e.g. 2026-11-30")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return accountService.getStatement(id, from, to);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Open an account for one or more holders at a branch")
    @ApiResponse(responseCode = "400", description = "Invalid fields",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Branch or customer not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public AccountResponse open(@Valid @RequestBody AccountRequest request) {
        return accountService.open(request);
    }

    @PostMapping("/{id}/holders/{customerId}")
    @Operation(summary = "Add a joint holder")
    @ApiResponse(responseCode = "404", description = "Account or customer not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The customer already holds the account",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "The account is closed",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public AccountResponse addHolder(@PathVariable Long id, @PathVariable Long customerId) {
        return accountService.addHolder(id, customerId);
    }

    @DeleteMapping("/{id}/holders/{customerId}")
    @Operation(summary = "Remove a holder; their cards for this account are blocked")
    @ApiResponse(responseCode = "404", description = "Account not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Not a holder, the last holder, or the account is closed",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public AccountResponse removeHolder(@PathVariable Long id, @PathVariable Long customerId) {
        return accountService.removeHolder(id, customerId);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Freeze, unfreeze or close the account; closing blocks its cards")
    @ApiResponse(responseCode = "400", description = "Invalid fields",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Account not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "The account is closed, or isn't empty when closing it",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public AccountResponse changeStatus(@PathVariable Long id, @Valid @RequestBody AccountStatusRequest request) {
        return accountService.changeStatus(id, request.status());
    }

    @PostMapping("/{id}/deposits")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Deposit cash")
    @ApiResponse(responseCode = "400", description = "Invalid fields",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Account not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The account was changed at the same time; try again",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "The account is frozen or closed",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TransactionResponse deposit(@PathVariable Long id, @Valid @RequestBody DepositRequest request) {
        return transactionService.deposit(id, request);
    }

    @PostMapping("/{id}/withdrawals")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Withdraw cash, at the counter or with a card (then the card rules apply)")
    @ApiResponse(responseCode = "400", description = "Invalid fields",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Account or card not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The account was changed at the same time; try again",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422",
            description = "Insufficient funds, the account isn't active, or the card is blocked, expired, "
                    + "for another account or over its daily limit",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TransactionResponse withdraw(@PathVariable Long id, @Valid @RequestBody WithdrawalRequest request) {
        return transactionService.withdraw(id, request);
    }

}
