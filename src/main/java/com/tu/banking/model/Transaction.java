package com.tu.banking.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.*;

import com.tu.banking.misc.BankingConstants.ValidationRules;
import com.tu.banking.model.enums.TransactionType;

@Builder
@Entity
@Table(name = "transactions",
        indexes = @Index(name = "idx_transactions_account_created", columnList = "account_id, created_at"))
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Transaction {
    @Id
    @Column(name = "transaction_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference", nullable = false, updatable = false)
    private UUID reference;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false)
    private TransactionType type;

    @Column(name = "amount", nullable = false, updatable = false, precision = ValidationRules.MONEY_PRECISION, scale = ValidationRules.MONEY_SCALE)
    private BigDecimal amount;

    @Column(name = "balance_after", nullable = false, updatable = false, precision = ValidationRules.MONEY_PRECISION, scale = ValidationRules.MONEY_SCALE)
    private BigDecimal balanceAfter;

    @Column(name = "description", nullable = true, updatable = false, length = ValidationRules.TRANSACTION_DESCRIPTION_MAX_LENGTH)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false, updatable = false)
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_id", nullable = true, updatable = false)
    private Card card;

    @PrePersist
    void onCreate() {
        if (reference == null) {
            reference = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
