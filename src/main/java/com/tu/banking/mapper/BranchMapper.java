package com.tu.banking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import com.tu.banking.dto.request.BranchRequest;
import com.tu.banking.dto.response.BranchResponse;
import com.tu.banking.model.Branch;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BranchMapper {

    BranchResponse toResponse(Branch branch);

    @Mapping(target = "id", ignore = true)
    Branch toEntity(BranchRequest request);

    @Mapping(target = "id", ignore = true)
    void updateEntity(@MappingTarget Branch branch, BranchRequest request);

}
