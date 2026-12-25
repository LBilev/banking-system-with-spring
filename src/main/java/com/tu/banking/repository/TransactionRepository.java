package com.tu.banking.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID; 

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.tu.banking.model.Transaction;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByReferenceOrderByIdAsc(UUID reference);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t
            WHERE t.card.id = :cardId
              AND t.type = com.tu.banking.model.enums.TransactionType.WITHDRAWAL
              AND t.createdAt >= :since
            """)
    BigDecimal sumCardWithdrawalsSince(Long cardId, LocalDateTime since);
    @Query("""
            SELECT t FROM Transaction t
            WHERE t.account.id = :accountId AND t.createdAt >= :from AND t.createdAt < :to
            ORDER BY t.createdAt, t.id
            """)
    List<Transaction> findStatement(Long accountId, LocalDateTime from, LocalDateTime to);
    Optional<Transaction> findFirstByAccountIdAndCreatedAtBeforeOrderByCreatedAtDescIdDesc(Long accountId, LocalDateTime before);

}

