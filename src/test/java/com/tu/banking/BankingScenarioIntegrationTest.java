package com.tu.banking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete; 
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.tu.banking.model.enums.TransactionType;
import com.tu.banking.model.enums.CardStatus; 
import com.tu.banking.repository.CardRepository; 
import com.tu.banking.repository.TransactionRepository;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:scenario")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BankingScenarioIntegrationTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-11-24T10:00:00Z"), ZoneOffset.UTC);

    @TestConfiguration
    static class FixedClockConfig {

        @Bean
        @Primary
        Clock fixedClock() {
            return FIXED_CLOCK;
        }

    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private CardRepository cardRepository;

    @Test
    void issuingACardWhileRemovingItsHolderLeavesNoActiveCard() throws Exception { 
        long branchId = id(send(post("/api/branches"), """
                { "code": "PLD01", "name": "Plovdiv", "city": "Plovdiv", "address": "1 Main St" }
                """));
        long first = id(send(post("/api/customers"), customer("Ana", "1000000011", "ana.race@example.com")));
        long second = id(send(post("/api/customers"), customer("Niko", "1000000012", "niko.race@example.com"))); 
        long accountId = id(send(post("/api/accounts"), """
                { "branchId": %d, "type": "CHECKING", "holderIds": [%d, %d] }
                """.formatted(branchId, first, second)));
        CountDownLatch start = new CountDownLatch(1); 
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) { 
            Future<Integer> issue = executor.submit(() -> { 
                start.await(); 
                return send(post("/api/cards"), """
                        { "accountId": %d, "holderId": %d, "dailyLimit": 200.00 }
                        """.formatted(accountId, second)).andReturn().getResponse().getStatus();
            }); 
            Future<Integer> remove = executor.submit(() -> { 
                start.await();
                return mockMvc.perform(delete("/api/accounts/{id}/holders/{holder}", accountId, second))
                        .andReturn().getResponse().getStatus();
            }); 
            start.countDown(); 
            assertThat(remove.get()).isEqualTo(200); 
            assertThat(issue.get()).isIn(201, 422); 
        }
        assertThat(cardRepository.findByAccountIdAndHolderId(accountId, second)) 
                .allMatch(card -> card.getStatus() == CardStatus.BLOCKED); 
    }

    @Test 
    void concurrentRetriesMoveMoneyOnlyOnceAndRejectChangedPayloads() throws Exception {
        long branchId = id(send(post("/api/branches"), """
                { "code": "BGS01", "name": "Burgas", "city": "Burgas", "address": "2 Main St" }
                """));
        long customerId = id(send(post("/api/customers"), customer("Eva", "1000000013", "eva.retry@example.com"))); 
        String accountJson = """
                { "branchId": %d, "type": "CHECKING", "holderIds": [%d] }
                """.formatted(branchId, customerId);
        long from = id(send(post("/api/accounts"), accountJson)); 
        long to = id(send(post("/api/accounts"), accountJson)); 
        send(post("/api/accounts/{id}/deposits", from), "{ \"amount\": 100.00 }") 
                .andExpect(status().isCreated()); 
        UUID key = UUID.randomUUID(); 
        String body = """
                { "fromAccountId": %d, "toAccountId": %d, "amount": 30.00 }
                """.formatted(from, to);
        CountDownLatch start = new CountDownLatch(1); 
        Callable<String> retry = () -> {
            start.await(); 
            return send(post("/api/transfers").header("Idempotency-Key", key), body) 
                    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(); 
        }; 
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) { 
            Future<String> first = executor.submit(retry); 
            Future<String> second = executor.submit(retry); 
            start.countDown(); 
            assertThat(first.get()).isEqualTo(second.get()); 
        } //update
        assertBalance(from, "70.00"); 
        assertBalance(to, "30.00"); 
        send(post("/api/transfers").header("Idempotency-Key", key), body.replace("30.00", "31.00")) 
                .andExpect(status().isConflict()); 
    }

    @Test 
    void aJointAccountLivesThroughDepositsTransfersCardLimitsAndAFreeze() throws Exception {
        long branchId = id(send(post("/api/branches"), """
                { "code": "VAR01", "name": "Varna Sea Garden", "city": "Varna", "address": "3 Primorski Blvd" }
                """).andExpect(status().isCreated()));
        long mariaId = id(send(post("/api/customers"), customer("Maria", "1000000001", "maria.scenario@example.com"))
                .andExpect(status().isCreated()));
        long ivanId = id(send(post("/api/customers"), customer("Ivan", "1000000002", "ivan.scenario@example.com"))
                .andExpect(status().isCreated()));

        long jointId = id(send(post("/api/accounts"), """
                { "branchId": %d, "type": "CHECKING", "holderIds": [%d, %d] }
                """.formatted(branchId, mariaId, ivanId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.holders.length()").value(2))
                .andExpect(jsonPath("$.iban").value(containsString("BG"))));
        long savingsId = id(send(post("/api/accounts"), """
                { "branchId": %d, "type": "SAVINGS", "holderIds": [%d] }
                """.formatted(branchId, mariaId))
                .andExpect(status().isCreated()));
        mockMvc.perform(get("/api/customers/{id}/accounts", mariaId))
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/customers/{id}/accounts", ivanId))
                .andExpect(jsonPath("$.length()").value(1));

        send(post("/api/accounts/{id}/deposits", jointId), """
                { "amount": 1000.00, "description": "Salary" }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balanceAfter").value(1000.00));
        assertBalance(jointId, "1000.00");

        String transfer = send(post("/api/transfers").header("Idempotency-Key", java.util.UUID.randomUUID()), """
                { "fromAccountId": %d, "toAccountId": %d, "amount": 300.00, "description": "Savings" }
                """.formatted(jointId, savingsId))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        assertThat(JsonPath.<String>read(transfer, "$.outgoing.type")).isEqualTo("TRANSFER_OUT");
        assertThat(JsonPath.<String>read(transfer, "$.incoming.type")).isEqualTo("TRANSFER_IN");
        assertThat(JsonPath.<String>read(transfer, "$.outgoing.reference"))
                .isEqualTo(JsonPath.read(transfer, "$.incoming.reference"));
        assertBalance(jointId, "700.00");
        assertBalance(savingsId, "300.00");

        long transactionsBefore = transactionRepository.count();
        send(post("/api/transfers").header("Idempotency-Key", java.util.UUID.randomUUID()), """
                { "fromAccountId": %d, "toAccountId": %d, "amount": 5000.00 }
                """.formatted(jointId, savingsId))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Insufficient funds: the balance is 700.00"));
        assertBalance(jointId, "700.00");
        assertBalance(savingsId, "300.00");
        assertThat(transactionRepository.count()).isEqualTo(transactionsBefore);

        long cardId = id(send(post("/api/cards"), """
                { "accountId": %d, "holderId": %d, "dailyLimit": 200.00 }
                """.formatted(jointId, ivanId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE")));
        send(post("/api/accounts/{id}/withdrawals", jointId), """
                { "amount": 150.00, "cardId": %d, "description": "ATM" }
                """.formatted(cardId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cardId").value(cardId));
        send(post("/api/accounts/{id}/withdrawals", jointId), """
                { "amount": 100.00, "cardId": %d }
                """.formatted(cardId))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(containsString("daily limit of 200.00")));
        assertBalance(jointId, "550.00");

        send(patch("/api/accounts/{id}/status", jointId), """
                { "status": "FROZEN" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"));
        send(post("/api/accounts/{id}/deposits", jointId), """
                { "amount": 10.00 }
                """)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Account %d is FROZEN".formatted(jointId)));
        assertBalance(jointId, "550.00");

        String today = LocalDate.now(FIXED_CLOCK).toString();
        mockMvc.perform(get("/api/accounts/{id}/statement", jointId).param("from", today).param("to", today))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openingBalance").value(0))
                .andExpect(jsonPath("$.closingBalance").value(550.00))
                .andExpect(jsonPath("$.transactions.length()").value(3))
                .andExpect(jsonPath("$.transactions[0].type").value("DEPOSIT"))
                .andExpect(jsonPath("$.transactions[0].balanceAfter").value(1000.00))
                .andExpect(jsonPath("$.transactions[1].type").value("TRANSFER_OUT"))
                .andExpect(jsonPath("$.transactions[1].balanceAfter").value(700.00))
                .andExpect(jsonPath("$.transactions[2].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$.transactions[2].balanceAfter").value(550.00));
    }

    @Test
    void twoParallelWithdrawalsCantBothSpendTheSameMoney() throws Exception {
        long branchId = id(send(post("/api/branches"), """
                { "code": "RSE01", "name": "Ruse Center", "city": "Ruse", "address": "5 Danube St" }
                """));
        long customerId = id(send(post("/api/customers"), customer("Elena", "1000000003", "elena.scenario@example.com")));
        long accountId = id(send(post("/api/accounts"), """
                { "branchId": %d, "type": "CHECKING", "holderIds": [%d] }
                """.formatted(branchId, customerId)));
        send(post("/api/accounts/{id}/deposits", accountId), """
                { "amount": 100.00 }
                """).andExpect(status().isCreated());

        CountDownLatch start = new CountDownLatch(1);
        Callable<Integer> withdraw80 = () -> {
            start.await();
            return send(post("/api/accounts/{id}/withdrawals", accountId), """
                    { "amount": 80.00 }
                    """).andReturn().getResponse().getStatus();
        };
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<Integer> first = executor.submit(withdraw80);
            Future<Integer> second = executor.submit(withdraw80);
            start.countDown();
            statuses.add(first.get());
            statuses.add(second.get());
        }

        assertThat(statuses).containsOnlyOnce(201);
        assertThat(statuses).anyMatch(status -> status == 409 || status == 422);
        assertBalance(accountId, "20.00");
        assertThat(transactionRepository.findAll())
                .filteredOn(transaction -> transaction.getAccount().getId().equals(accountId))
                .filteredOn(transaction -> transaction.getType() == TransactionType.WITHDRAWAL)
                .hasSize(1);
    }

    private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
            String json) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void assertBalance(long accountId, String expected) throws Exception {
        String account = mockMvc.perform(get("/api/accounts/{id}", accountId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(new BigDecimal(JsonPath.read(account, "$.balance").toString())).isEqualByComparingTo(expected);
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private static String customer(String firstName, String nationalId, String email) {
        return """
                { "firstName": "%s", "lastName": "Scenario", "nationalId": "%s", "email": "%s",
                  "dateOfBirth": "1990-01-01" }
                """.formatted(firstName, nationalId, email);
    }

}

