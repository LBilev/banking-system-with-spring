package com.tu.banking.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    private static final String DESCRIPTION = """
            Core API for a small community bank that has outgrown its spreadsheets.

            It manages customers, **joint accounts** at branches, **debit cards with a daily withdrawal limit** \
            and an **append-only ledger** of transactions. Every movement of money goes through one service that \
            checks the balance, the account's status and the card's limits in a single database transaction, so:

            - an account can never be overdrawn, and two parallel withdrawals can't both spend the same money
            - a stolen card can't empty the account in one day
            - a transfer changes both balances or neither
            - customers get a statement for any period, and branch managers get a list of dormant accounts

            Errors are returned as RFC 9457 problem details: **400** invalid fields, **404** not found, \
            **409** conflict with existing data, **422** a business rule was broken.
            """;

    @Bean
    public OpenAPI bankingOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Community Bank API")
                .version("1.0")
                .description(DESCRIPTION));
    }

}
