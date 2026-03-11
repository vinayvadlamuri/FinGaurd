package com.fintech.fraud.repository;

import com.fintech.fraud.model.TransactionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRecordRepository extends JpaRepository<TransactionRecord, UUID> {
    Optional<TransactionRecord> findByTransactionId(String transactionId);
    List<TransactionRecord> findByAccountIdAndTransactionDateBetween(String accountId, LocalDateTime from, LocalDateTime to);
}
