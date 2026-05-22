package com.example.bank_backend.repository;

import com.example.bank_backend.entity.TransactionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository extends JpaRepository<TransactionRecord, Long> {
    List<TransactionRecord> findByAccountIdOrderByCreatedAtDesc(Long accountId);
    boolean existsByTxnRef(String txnRef);
}
