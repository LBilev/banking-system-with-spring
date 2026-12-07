package com.tu.banking.service;

import java.math.BigInteger;
import java.util.random.RandomGenerator;

import org.springframework.stereotype.Component;

import com.tu.banking.misc.BankingConstants.Defaults;
import com.tu.banking.model.Branch;
import com.tu.banking.model.enums.AccountType;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class IbanGenerator {

    private static final BigInteger MODULUS = BigInteger.valueOf(97);
    private static final int ACCOUNT_NUMBER_BOUND = 100_000_000;

    private final RandomGenerator random;

    public String generate(Branch branch, AccountType type) {
        String bban = Defaults.IBAN_BANK_CODE
                + "%04d".formatted(branch.getId() % 10_000)
                + (type == AccountType.SAVINGS ? Defaults.IBAN_SAVINGS_TYPE : Defaults.IBAN_CHECKING_TYPE)
                + "%08d".formatted(random.nextInt(ACCOUNT_NUMBER_BOUND));
        return Defaults.IBAN_COUNTRY_CODE + "%02d".formatted(checkDigits(bban)) + bban;
    }

    public static boolean isValid(String iban) {
        String rearranged = iban.substring(4) + iban.substring(0, 4);
        return toNumber(rearranged).mod(MODULUS).intValue() == 1;
    }

    private static int checkDigits(String bban) {
        return 98 - toNumber(bban + Defaults.IBAN_COUNTRY_CODE + "00").mod(MODULUS).intValue();
    }

    private static BigInteger toNumber(String text) {
        StringBuilder digits = new StringBuilder();
        for (char c : text.toCharArray()) {
            digits.append(Character.getNumericValue(c));
        }
        return new BigInteger(digits.toString());
    }

}
