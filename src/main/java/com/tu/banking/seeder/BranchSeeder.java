package com.tu.banking.seeder;

import java.util.List;

import org.springframework.stereotype.Component;

import com.tu.banking.misc.BankingConstants.SeedData;
import com.tu.banking.model.Branch;
import com.tu.banking.repository.BranchRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
class BranchSeeder {

    private final BranchRepository branchRepository;

    void seed() {
        branchRepository.saveAll(List.of(
                Branch.builder()
                        .code(SeedData.SOFIA_BRANCH).name("Sofia Center").city("Sofia").address("1 Vitosha Blvd")
                        .build(),
                Branch.builder()
                        .code(SeedData.PLOVDIV_BRANCH).name("Plovdiv Main").city("Plovdiv").address("15 Glavna St")
                        .build()));
    }

}
