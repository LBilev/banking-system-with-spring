package com.tu.banking.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.*;
import lombok.*;

import com.tu.banking.misc.BankingConstants.ValidationRules;
import com.tu.banking.model.enums.CardStatus;

@Builder
@Entity
@Table(name = "cards")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Card {
    @Id
    @Column(name = "card_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "masked_number", nullable = false, length = ValidationRules.MASKED_CARD_NUMBER_LENGTH)
    private String maskedNumber;

    @Column(name = "expires_at", nullable = false)
    private LocalDate expiresAt;

    @Column(name = "daily_limit", nullable = false, precision = ValidationRules.MONEY_PRECISION, scale = ValidationRules.MONEY_SCALE)
    private BigDecimal dailyLimit;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CardStatus status = CardStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer holder;
}
