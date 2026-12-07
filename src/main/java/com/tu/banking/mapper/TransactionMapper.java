package com.tu.banking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.tu.banking.dto.response.TransactionResponse;
import com.tu.banking.model.Transaction;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TransactionMapper {

    @Mapping(target = "accountId", source = "account.id")
    @Mapping(target = "cardId", source = "card.id")
    TransactionResponse toResponse(Transaction transaction);

}
