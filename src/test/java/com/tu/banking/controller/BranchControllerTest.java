package com.tu.banking.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.tu.banking.dto.response.BranchResponse;
import com.tu.banking.exception.ConflictException;
import com.tu.banking.service.BranchService;

@WebMvcTest(BranchController.class)
class BranchControllerTest {

    private static final BranchResponse SOFIA = new BranchResponse(1L, "SOF01", "Sofia Center", "Sofia", "1 Vitosha Blvd");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BranchService branchService;

    @Test
    void getAllReturnsTheBranches() throws Exception {
        when(branchService.getAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(SOFIA)));

        mockMvc.perform(get("/api/branches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].code").value("SOF01"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void createReturns201AndTheBranch() throws Exception {
        when(branchService.create(any())).thenReturn(SOFIA);

        mockMvc.perform(post("/api/branches").contentType(MediaType.APPLICATION_JSON).content("""
                        { "code": "SOF01", "name": "Sofia Center", "city": "Sofia", "address": "1 Vitosha Blvd" }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createRejectsAnInvalidCodeAndMissingFields() throws Exception {
        mockMvc.perform(post("/api/branches").contentType(MediaType.APPLICATION_JSON).content("""
                        { "code": "sofia", "name": "Sofia Center" }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors.code").value("Branch code must be 3 capital letters and 2 digits, e.g. SOF01"))
                .andExpect(jsonPath("$.errors.city").value("City is required"))
                .andExpect(jsonPath("$.errors.address").value("Address is required"));
        verifyNoInteractions(branchService);
    }

    @Test
    void aDuplicateCodeIs409() throws Exception {
        when(branchService.create(any())).thenThrow(new ConflictException("Branch code is already in use"));

        mockMvc.perform(post("/api/branches").contentType(MediaType.APPLICATION_JSON).content("""
                        { "code": "SOF01", "name": "Sofia Center", "city": "Sofia", "address": "1 Vitosha Blvd" }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Branch code is already in use"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/branches/1")).andExpect(status().isNoContent());

        verify(branchService).delete(1L);
    }

    @Test
    void deletingABranchWithAccountsIs409() throws Exception {
        doThrow(new ConflictException("Branch still manages accounts")).when(branchService).delete(1L);

        mockMvc.perform(delete("/api/branches/1")).andExpect(status().isConflict());
    }

}
