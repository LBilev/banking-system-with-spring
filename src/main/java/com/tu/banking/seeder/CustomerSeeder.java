package com.tu.banking.seeder;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import com.tu.banking.misc.BankingConstants.SeedData;
import com.tu.banking.model.Customer;
import com.tu.banking.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
class CustomerSeeder {

    private final CustomerRepository customerRepository;

    void seed() {
        customerRepository.saveAll(List.of(
                customer("Maria", "Petrova", SeedData.MARIA_NATIONAL_ID, "maria.petrova@example.com",
                        "+359888000001", LocalDate.of(1990, 3, 14)),
                customer("Ivan", "Petrov", SeedData.IVAN_NATIONAL_ID, "ivan.petrov@example.com",
                        "+359888000002", LocalDate.of(1988, 7, 2)),
                customer("Elena", "Georgieva", SeedData.ELENA_NATIONAL_ID, "elena.georgieva@example.com",
                        "+359888000003", LocalDate.of(1975, 11, 20)),
                customer("Georgi", "Dimitrov", SeedData.GEORGI_NATIONAL_ID, "georgi.dimitrov@example.com",
                        null, LocalDate.of(1962, 1, 9))));
    }

    private static Customer customer(String firstName, String lastName, String nationalId, String email,
            String phoneNumber, LocalDate dateOfBirth) {
        return Customer.builder()
                .firstName(firstName).lastName(lastName).nationalId(nationalId).email(email)
                .phoneNumber(phoneNumber).dateOfBirth(dateOfBirth)
                .build();
    }

}
