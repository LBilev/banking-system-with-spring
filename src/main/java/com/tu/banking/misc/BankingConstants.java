package com.tu.banking.misc;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class BankingConstants {

    private BankingConstants() {
    }

    public static final class ExceptionMessages {

        public static final String VALIDATION_FAILED = "Validation failed";
        public static final String CONCURRENT_UPDATE =
                "The data was changed by another request at the same time. Reload it and try again";
        public static final String DATA_CONFLICT = "The request conflicts with existing data";
        public static final String DATA_NOT_SAVED = "The data couldn't be saved";

        public static final String BRANCH_NOT_FOUND = "Branch %d not found";
        public static final String BRANCH_CODE_IN_USE = "Branch code is already in use";
        public static final String BRANCH_HAS_ACCOUNTS = "Branch still manages accounts";

        public static final String CUSTOMER_NOT_FOUND = "Customer %d not found";
        public static final String CUSTOMER_NATIONAL_ID_IN_USE = "Customer national ID is already in use";
        public static final String CUSTOMER_EMAIL_IN_USE = "Customer email is already in use";
        public static final String CUSTOMER_PHONE_NUMBER_IN_USE = "Customer phone number is already in use";
        public static final String CUSTOMER_UNDERAGE = "Customer must be at least %d years old";
        public static final String CUSTOMER_HAS_OPEN_ACCOUNTS = "Customer still holds accounts that aren't closed";

        public static final String ACCOUNT_NOT_FOUND = "Account %d not found";
        public static final String ACCOUNT_NOT_ACTIVE = "Account %d is %s";
        public static final String ACCOUNT_CLOSED = "Account %d is closed and can't be changed";
        public static final String ACCOUNT_BALANCE_NOT_ZERO = "Only an account with a balance of 0 can be closed";
        public static final String ALREADY_HOLDER = "Customer %d already holds account %d";
        public static final String NOT_A_HOLDER = "Customer %d doesn't hold account %d";
        public static final String LAST_HOLDER = "An account needs at least one holder";

        public static final String CARD_NOT_FOUND = "Card %d not found";
        public static final String CARD_HOLDER_NOT_ACCOUNT_HOLDER = "A card can only be issued to one of the account's holders";
        public static final String CARD_NOT_FOR_ACCOUNT = "Card %d doesn't belong to account %d";
        public static final String CARD_BLOCKED = "Card %d is blocked";
        public static final String CARD_EXPIRED = "Card %d expired on %s";
        public static final String DAILY_LIMIT_EXCEEDED =
                "This withdrawal would exceed the card's daily limit of %s; %s has already been withdrawn today";

        public static final String INSUFFICIENT_FUNDS = "Insufficient funds: the balance is %s";
        public static final String MAX_BALANCE_EXCEEDED = "The balance can't be more than %s";
        public static final String STATEMENT_DATES_OUT_OF_RANGE = "Statement dates must be between %s and %s";
        public static final String SAME_ACCOUNT_TRANSFER = "Can't transfer to the same account";
        public static final String CURRENCY_MISMATCH = "Can't transfer between %s and %s accounts";
        public static final String INVALID_PERIOD = "The start of the period must not be after its end";
        public static final String INVALID_DORMANT_DAYS = "Days must be at least 1";

        public static final String SEED_ROW_MISSING = "Cannot seed: %s '%s' does not exist";

        private ExceptionMessages() {
        }

    }

    public static final class ValidationMessages {

        public static final String BRANCH_CODE_REQUIRED = "Branch code is required";
        public static final String BRANCH_CODE_INVALID = "Branch code must be 3 capital letters and 2 digits, e.g. SOF01";
        public static final String BRANCH_NAME_REQUIRED = "Branch name is required";
        public static final String BRANCH_NAME_LENGTH = "Branch name must be at most {max} characters";
        public static final String CITY_REQUIRED = "City is required";
        public static final String CITY_LENGTH = "City must be at most {max} characters";
        public static final String ADDRESS_REQUIRED = "Address is required";
        public static final String ADDRESS_LENGTH = "Address must be at most {max} characters";

        public static final String FIRST_NAME_REQUIRED = "First name is required";
        public static final String FIRST_NAME_LENGTH = "First name must be between {min} and {max} characters";
        public static final String LAST_NAME_REQUIRED = "Last name is required";
        public static final String LAST_NAME_LENGTH = "Last name must be between {min} and {max} characters";
        public static final String NATIONAL_ID_REQUIRED = "National ID is required";
        public static final String NATIONAL_ID_INVALID = "National ID must be exactly 10 digits";
        public static final String EMAIL_REQUIRED = "Email is required";
        public static final String EMAIL_INVALID = "Email should be valid";
        public static final String EMAIL_LENGTH = "Email must be at most {max} characters";
        public static final String PHONE_NUMBER_INVALID = "Phone number must be in the format +359888123456";
        public static final String DATE_OF_BIRTH_REQUIRED = "Date of birth is required";
        public static final String DATE_OF_BIRTH_PAST = "Date of birth must be in the past";

        public static final String BRANCH_REQUIRED = "Branch is required";
        public static final String ACCOUNT_TYPE_REQUIRED = "Account type is required";
        public static final String HOLDERS_REQUIRED = "An account needs at least one holder";
        public static final String HOLDER_ID_REQUIRED = "Holder ids can't be empty";
        public static final String ACCOUNT_STATUS_REQUIRED = "Account status is required";

        public static final String ACCOUNT_REQUIRED = "Account is required";
        public static final String HOLDER_REQUIRED = "Card holder is required";
        public static final String DAILY_LIMIT_REQUIRED = "Daily limit is required";

        public static final String AMOUNT_REQUIRED = "Amount is required";
        public static final String MONEY_MIN = "Must be at least {value}";
        public static final String MONEY_FORMAT =
                "Must have at most {integer} digits before and {fraction} after the decimal point";
        public static final String DESCRIPTION_LENGTH = "Description must be at most {max} characters";
        public static final String FROM_ACCOUNT_REQUIRED = "The account to transfer from is required";
        public static final String TO_ACCOUNT_REQUIRED = "The account to transfer to is required";

        private ValidationMessages() {
        }

    }

    public static final class ValidationRules {

        public static final String PHONE_NUMBER_PATTERN = "^\\+[1-9]\\d{7,14}$";
        public static final int PHONE_NUMBER_MAX_LENGTH = 16;

        public static final String BRANCH_CODE_PATTERN = "^[A-Z]{3}\\d{2}$";
        public static final int BRANCH_CODE_LENGTH = 5;
        public static final int BRANCH_NAME_MAX_LENGTH = 50;
        public static final int CITY_MAX_LENGTH = 50;
        public static final int ADDRESS_MAX_LENGTH = 255;

        public static final int FIRST_NAME_MIN_LENGTH = 2;
        public static final int FIRST_NAME_MAX_LENGTH = 50;
        public static final int LAST_NAME_MIN_LENGTH = 2;
        public static final int LAST_NAME_MAX_LENGTH = 50;
        public static final String NATIONAL_ID_PATTERN = "^\\d{10}$";
        public static final int NATIONAL_ID_LENGTH = 10;
        public static final int EMAIL_MAX_LENGTH = 255;

        public static final int IBAN_MAX_LENGTH = 34;
        public static final int CURRENCY_CODE_LENGTH = 3;

        public static final int MASKED_CARD_NUMBER_LENGTH = 19;

        public static final int TRANSACTION_DESCRIPTION_MAX_LENGTH = 140;

        public static final int MONEY_PRECISION = 19;
        public static final int MONEY_SCALE = 2;
        public static final int MONEY_INTEGER_DIGITS = MONEY_PRECISION - MONEY_SCALE;
        public static final String MIN_AMOUNT = "0.01";

        private ValidationRules() {
        }

    }

    public static final class Defaults {

        public static final String CURRENCY = "EUR";
        public static final BigDecimal MAX_BALANCE = new BigDecimal("99999999999999999.99");
        public static final LocalDate EARLIEST_STATEMENT_DATE = LocalDate.of(1900, 1, 1);
        public static final LocalDate LATEST_STATEMENT_DATE = LocalDate.of(9999, 12, 31);
        public static final int MIN_CUSTOMER_AGE = 18;
        public static final int CARD_VALIDITY_YEARS = 4;
        public static final String MASKED_CARD_PREFIX = "**** **** **** ";

        public static final String IBAN_COUNTRY_CODE = "BG";
        public static final String IBAN_BANK_CODE = "TUBK";
        public static final String IBAN_CHECKING_TYPE = "10";
        public static final String IBAN_SAVINGS_TYPE = "20";

        private Defaults() {
        }

    }

    public static final class SeedData {

        public static final String SOFIA_BRANCH = "SOF01";
        public static final String PLOVDIV_BRANCH = "PLV01";

        public static final String MARIA_NATIONAL_ID = "0000000001";
        public static final String IVAN_NATIONAL_ID = "0000000002";
        public static final String ELENA_NATIONAL_ID = "0000000003";
        public static final String GEORGI_NATIONAL_ID = "0000000004";

        public static final String JOINT_ACCOUNT_IBAN = "BG74TUBK00011000000001";
        public static final String SAVINGS_ACCOUNT_IBAN = "BG02TUBK00012000000002";
        public static final String DORMANT_ACCOUNT_IBAN = "BG55TUBK00021000000003";

        private SeedData() {
        }

    }

    public static final class LogMessages {

        public static final String ALREADY_SEEDED = "The database already has data. Skipping the demo data.";
        public static final String SEEDED = "Demo data seeded successfully.";

        private LogMessages() {
        }

    }

}
