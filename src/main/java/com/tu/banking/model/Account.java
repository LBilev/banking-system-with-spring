package com.tu.banking.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.*;
import lombok.*;

import com.tu.banking.misc.BankingConstants.Defaults;
import com.tu.banking.misc.BankingConstants.ValidationRules;
import com.tu.banking.model.enums.AccountStatus;
import com.tu.banking.model.enums.AccountType;

@Builder
@Entity
@Table(name = "accounts")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Account {
    @Id
    @Column(name = "account_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "iban", nullable = false, unique = true, length = ValidationRules.IBAN_MAX_LENGTH)
    private String iban;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private AccountType type;

    @Builder.Default
    @Column(name = "currency", nullable = false, length = ValidationRules.CURRENCY_CODE_LENGTH)
    private String currency = Defaults.CURRENCY;

    @Builder.Default
    @Column(name = "balance", nullable = false, precision = ValidationRules.MONEY_PRECISION, scale = ValidationRules.MONEY_SCALE)
    private BigDecimal balance = BigDecimal.ZERO;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AccountStatus status = AccountStatus.ACTIVE;

    @Column(name = "opened_at", nullable = false, updatable = false)
    private LocalDateTime openedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Builder.Default
    @ManyToMany
    @JoinTable(name = "account_holders",
            joinColumns = @JoinColumn(name = "account_id"),
            inverseJoinColumns = @JoinColumn(name = "customer_id"))
    private Set<Customer> holders = new HashSet<>();

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @PrePersist
    void onCreate() {
        if (openedAt == null) {
            openedAt = LocalDateTime.now();
        }
    }
}
