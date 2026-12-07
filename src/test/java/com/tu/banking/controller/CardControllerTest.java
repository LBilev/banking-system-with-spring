package com.tu.banking.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tu.banking.dto.response.CardResponse;
import com.tu.banking.exception.BusinessRuleException;
import com.tu.banking.model.enums.CardStatus;
import com.tu.banking.service.CardService;

@WebMvcTest(CardController.class)
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CardService cardService;

    @Test
    void issuingACardReturns201() throws Exception {
        when(cardService.issue(any())).thenReturn(card(CardStatus.ACTIVE));

        mockMvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON).content("""
                        { "accountId": 10, "holderId": 1, "dailyLimit": 200.00 }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maskedNumber").value("**** **** **** 4821"))
                .andExpect(jsonPath("$.expiresAt").value("2030-11-24"));
    }

    @Test
    void aCardWithoutADailyLimitIs400() throws Exception {
        mockMvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON).content("""
                        { "accountId": 10, "holderId": 1 }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dailyLimit").value("Daily limit is required"));
        verifyNoInteractions(cardService);
    }

    @Test
    void aCardForSomeoneWhoDoesntHoldTheAccountIs422() throws Exception {
        when(cardService.issue(any()))
                .thenThrow(new BusinessRuleException("A card can only be issued to one of the account's holders"));

        mockMvc.perform(post("/api/cards").contentType(MediaType.APPLICATION_JSON).content("""
                        { "accountId": 10, "holderId": 3, "dailyLimit": 200.00 }
                        """))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void blockingACardReturnsItBlocked() throws Exception {
        when(cardService.block(5L)).thenReturn(card(CardStatus.BLOCKED));

        mockMvc.perform(patch("/api/cards/5/block"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));
    }

    private static CardResponse card(CardStatus status) {
        return new CardResponse(5L, "**** **** **** 4821", LocalDate.of(2030, 11, 24), new BigDecimal("200.00"),
                status, 10L, 1L);
    }

}
