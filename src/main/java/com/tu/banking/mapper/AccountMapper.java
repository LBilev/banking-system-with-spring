package com.tu.banking.mapper;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.tu.banking.dto.request.AccountRequest;
import com.tu.banking.dto.response.AccountResponse;
import com.tu.banking.dto.response.HolderSummary;
import com.tu.banking.model.Account;
import com.tu.banking.model.Customer;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AccountMapper {

    @Mapping(target = "branchId", source = "branch.id")
    @Mapping(target = "branchCode", source = "branch.code")
    AccountResponse toResponse(Account account);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "iban", ignore = true)
    @Mapping(target = "currency", ignore = true)
    @Mapping(target = "balance", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "openedAt", ignore = true)
    @Mapping(target = "branch", ignore = true)
    @Mapping(target = "holders", ignore = true)
    @Mapping(target = "version", ignore = true)
    Account toEntity(AccountRequest request);

    HolderSummary toHolderSummary(Customer customer);

    default List<HolderSummary> toHolderSummaries(Set<Customer> holders) {
        return holders.stream()
                .sorted(Comparator.comparing(Customer::getId))
                .map(this::toHolderSummary)
                .toList();
    }

}
