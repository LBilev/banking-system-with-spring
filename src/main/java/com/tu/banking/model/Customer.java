package com.tu.banking.model;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.*;
import lombok.*;

import com.tu.banking.misc.BankingConstants.ValidationRules;

@Builder
@Entity
@Table(name = "customers")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Customer {
    @Id
    @Column(name = "customer_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = ValidationRules.FIRST_NAME_MAX_LENGTH)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = ValidationRules.LAST_NAME_MAX_LENGTH)
    private String lastName;

    @Column(name = "national_id", nullable = false, unique = true, length = ValidationRules.NATIONAL_ID_LENGTH)
    private String nationalId;

    @Column(name = "email", nullable = false, unique = true, length = ValidationRules.EMAIL_MAX_LENGTH)
    private String email;

    @Column(name = "phone_number", nullable = true, unique = true, length = ValidationRules.PHONE_NUMBER_MAX_LENGTH)
    private String phoneNumber;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Builder.Default
    @ManyToMany(mappedBy = "holders")
    private Set<Account> accounts = new HashSet<>();

    @Builder.Default
    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted = false;
}
