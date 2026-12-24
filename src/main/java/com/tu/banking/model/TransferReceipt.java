package com.tu.banking.model;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "transfer_receipts", uniqueConstraints = @UniqueConstraint(
        name = "uk_transfer_source_key", columnNames = { "source_id", "request_key" }))
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferReceipt {
    @Id
    @Column(name = "reference", nullable = false)
    private UUID reference;

    @Column(name = "source_id", nullable = false, updatable = false)
    private Long sourceId;

    @Column(name = "request_key", nullable = false, updatable = false)
    private UUID requestKey;

    @Column(name = "destination_id", nullable = false, updatable = false)
    private Long destinationId;

    @Column(nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal amount;

    @Column(updatable = false)
    private String description;
}
