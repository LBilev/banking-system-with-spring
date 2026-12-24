package com.tu.banking.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.tu.banking.model.Account;
import com.tu.banking.model.enums.AccountStatus;
import org.springframework.data.jpa.repository.Lock; 
import jakarta.persistence.LockModeType;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findByIdForUpdate(Long id);

    boolean existsByIban(String iban);

    Optional<Account> findByIban(String iban);

    boolean existsByBranchId(Long branchId);

    List<Account> findByHoldersId(Long customerId);

    boolean existsByHoldersIdAndStatusNot(Long customerId, AccountStatus status);

    @Query("""
            SELECT a FROM Account a
            WHERE a.status = com.tu.banking.model.enums.AccountStatus.ACTIVE
              AND a.openedAt < :since
              AND NOT EXISTS (SELECT t FROM Transaction t WHERE t.account = a AND t.createdAt >= :since)
            ORDER BY a.openedAt
            """)
    List<Account> findDormantSince(LocalDateTime since);
}
