package com.tu.banking.model;

import jakarta.persistence.*;
import lombok.*;

import com.tu.banking.misc.BankingConstants.ValidationRules;

@Builder
@Entity
@Table(name = "branches")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Branch {
    @Id
    @Column(name = "branch_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = ValidationRules.BRANCH_CODE_LENGTH)
    private String code;

    @Column(name = "name", nullable = false, length = ValidationRules.BRANCH_NAME_MAX_LENGTH)
    private String name;

    @Column(name = "city", nullable = false, length = ValidationRules.CITY_MAX_LENGTH)
    private String city;

    @Column(name = "address", nullable = false, length = ValidationRules.ADDRESS_MAX_LENGTH)
    private String address;
}
