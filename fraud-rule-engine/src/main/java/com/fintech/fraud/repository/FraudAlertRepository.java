package com.fintech.fraud.repository;

import com.fintech.fraud.model.FraudAlert;
import com.fintech.fraud.model.enums.AlertStatus;
import com.fintech.fraud.model.enums.FraudSeverity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.UUID;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, UUID>, JpaSpecificationExecutor<FraudAlert> {
    long countByStatus(AlertStatus status);

    @Query("SELECT fa.severity, COUNT(fa) FROM FraudAlert fa GROUP BY fa.severity")
    List<Object[]> countBySeverity();

    @Query("SELECT fr.ruleType, COUNT(fa) FROM FraudAlert fa JOIN fa.fraudRule fr GROUP BY fr.ruleType")
    List<Object[]> countByRuleType();
}
