package com.tu.banking.service;

import static com.tu.banking.service.ServiceTestData.branch;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.tu.banking.dto.request.BranchRequest;
import com.tu.banking.exception.ConflictException;
import com.tu.banking.exception.ResourceNotFoundException;
import com.tu.banking.mapper.BranchMapper;
import com.tu.banking.model.Branch;
import com.tu.banking.repository.AccountRepository;
import com.tu.banking.repository.BranchRepository;

@ExtendWith(MockitoExtension.class)
class BranchServiceTest {

    @Mock
    private BranchRepository branchRepository;

    @Mock
    private AccountRepository accountRepository;

    private BranchService branchService;

    @BeforeEach
    void setUp() {
        branchService = new BranchService(branchRepository, accountRepository, Mappers.getMapper(BranchMapper.class));
    }

    @Test
    void createRejectsACodeThatIsAlreadyUsed() {
        when(branchRepository.existsByCode("SOF01")).thenReturn(true);

        assertThatThrownBy(() -> branchService.create(request("SOF01")))
                .isInstanceOf(ConflictException.class);
        verify(branchRepository, never()).save(any());
    }

    @Test
    void updateLetsABranchKeepItsOwnCode() {
        Branch branch = branch(1);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(branchRepository.save(branch)).thenReturn(branch);

        assertThat(branchService.update(1L, request("SOF01")).code()).isEqualTo("SOF01");
        verify(branchRepository, never()).existsByCode(anyString());
    }

    @Test
    void deleteRefusesABranchThatStillManagesAccounts() {
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch(1)));
        when(accountRepository.existsByBranchId(1L)).thenReturn(true);

        assertThatThrownBy(() -> branchService.delete(1L)).isInstanceOf(ConflictException.class);
        verify(branchRepository, never()).delete(any());
    }

    @Test
    void aMissingBranchIsNotFound() {
        when(branchRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> branchService.findBranch(9L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Branch 9 not found");
    }

    private static BranchRequest request(String code) {
        return new BranchRequest(code, "Sofia Center", "Sofia", "1 Vitosha Blvd");
    }

}
