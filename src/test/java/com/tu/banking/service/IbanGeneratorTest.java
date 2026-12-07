package com.tu.banking.service;

import static com.tu.banking.service.ServiceTestData.branch;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Random;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import com.tu.banking.model.enums.AccountType;

class IbanGeneratorTest {

    private final IbanGenerator generator = new IbanGenerator(new Random());

    @RepeatedTest(20)
    void generatedIbansAreBulgarianAndHaveValidCheckDigits() {
        String iban = generator.generate(branch(7), AccountType.SAVINGS);

        assertThat(iban).hasSize(22).startsWith("BG").contains("TUBK000720");
        assertThat(IbanGenerator.isValid(iban)).isTrue();
    }

    @Test
    void theCheckDigitsMatchAPublishedExample() {
        assertThat(IbanGenerator.isValid("GB82WEST12345698765432")).isTrue();
        assertThat(IbanGenerator.isValid("GB82WEST12345698765433")).isFalse();
    }

}
