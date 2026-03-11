package com.fintech.delivery.repository;

import com.fintech.delivery.model.Statement;
import com.fintech.delivery.model.enums.StatementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;
import java.util.UUID;

public interface StatementRepository extends JpaRepository<Statement, UUID>, JpaSpecificationExecutor<Statement> {
    Optional<Statement> findByIdAndStatusNot(UUID id, StatementStatus status);
    Optional<Statement> findByIdAndCustomerIdAndStatusNot(UUID id, String customerId, StatementStatus status);
}
