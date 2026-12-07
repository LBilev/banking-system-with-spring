package com.tu.banking.controller;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

import com.tu.banking.dto.request.CardRequest;
import com.tu.banking.dto.response.CardResponse;
import com.tu.banking.service.CardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@Tag(name = "Cards", description = "Debit cards with a daily withdrawal limit")
public class CardController {

    private final CardService cardService;

    @GetMapping
    @Operation(summary = "List cards, one page at a time")
    public PagedModel<CardResponse> getAll(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(cardService.getAll(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a card")
    @ApiResponse(responseCode = "404", description = "Card not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CardResponse getById(@PathVariable Long id) {
        return cardService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Issue a card for an account to one of its holders")
    @ApiResponse(responseCode = "400", description = "Invalid fields",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Account or customer not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "The account isn't active, or the customer doesn't hold it",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CardResponse issue(@Valid @RequestBody CardRequest request) {
        return cardService.issue(request);
    }

    @PatchMapping("/{id}/block")
    @Operation(summary = "Block a card, e.g. when it's lost or stolen")
    @ApiResponse(responseCode = "404", description = "Card not found",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public CardResponse block(@PathVariable Long id) {
        return cardService.block(id);
    }

}
