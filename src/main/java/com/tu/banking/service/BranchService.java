package com.tu.banking.service;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tu.banking.dto.request.BranchRequest;
import com.tu.banking.dto.response.BranchResponse;
import com.tu.banking.exception.ConflictException;
import com.tu.banking.exception.ResourceNotFoundException;
import com.tu.banking.mapper.BranchMapper;
import com.tu.banking.misc.BankingConstants.ExceptionMessages;
import com.tu.banking.model.Branch;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.BranchRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class BranchService {

    private final BranchRepository branchRepository;
    private final AccountRepository accountRepository;
    private final BranchMapper branchMapper;

    @Transactional(readOnly = true)
    public Page<BranchResponse> getAll(Pageable pageable) {
        return branchRepository.findAll(pageable).map(branchMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public BranchResponse getById(Long id) {
        return branchMapper.toResponse(findBranch(id));
    }

    public BranchResponse create(BranchRequest request) {
        if (branchRepository.existsByCode(request.code())) {
            throw new ConflictException(ExceptionMessages.BRANCH_CODE_IN_USE);
        }
        return branchMapper.toResponse(branchRepository.save(branchMapper.toEntity(request)));
    }

    public BranchResponse update(Long id, BranchRequest request) {
        Branch branch = findBranch(id);
        if (!request.code().equals(branch.getCode()) && branchRepository.existsByCode(request.code())) {
            throw new ConflictException(ExceptionMessages.BRANCH_CODE_IN_USE);
        }
        branchMapper.updateEntity(branch, request);
        return branchMapper.toResponse(branchRepository.save(branch));
    }

    public void delete(Long id) {
        Branch branch = findBranch(id);
        if (accountRepository.existsByBranchId(id)) {
            throw new ConflictException(ExceptionMessages.BRANCH_HAS_ACCOUNTS);
        }
        branchRepository.delete(branch);
    }

    @Transactional(readOnly = true)
    public Branch findBranch(Long id) {
        return branchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ExceptionMessages.BRANCH_NOT_FOUND.formatted(id)));
    }

}
