package com.tu.banking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.tu.banking.dto.request.CardRequest;
import com.tu.banking.dto.response.CardResponse;
import com.tu.banking.model.Card;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CardMapper {

    @Mapping(target = "accountId", source = "account.id")
    @Mapping(target = "holderId", source = "holder.id")
    CardResponse toResponse(Card card);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "maskedNumber", ignore = true)
    @Mapping(target = "expiresAt", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "account", ignore = true)
    @Mapping(target = "holder", ignore = true)
    Card toEntity(CardRequest request);

}
