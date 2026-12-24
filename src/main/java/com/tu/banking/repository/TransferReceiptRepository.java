package com.tu.banking.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.tu.banking.model.TransferReceipt;

public interface TransferReceiptRepository extends JpaRepository<TransferReceipt, UUID> {
    Optional<TransferReceipt> findBySourceIdAndRequestKey(Long sourceId, UUID requestKey);
}
