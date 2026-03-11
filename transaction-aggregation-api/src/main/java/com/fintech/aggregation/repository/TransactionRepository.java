package com.fintech.aggregation.repository;

import com.fintech.aggregation.model.Transaction;
import com.fintech.aggregation.model.enums.DataSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {
    boolean existsByExternalIdAndSource(String externalId, DataSource source);
    List<Transaction> findByAccountId(UUID accountId);
}
