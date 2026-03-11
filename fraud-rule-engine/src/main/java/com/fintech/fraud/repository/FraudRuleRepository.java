package com.fintech.fraud.repository;

import com.fintech.fraud.model.FraudRule;
import com.fintech.fraud.model.enums.RuleType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FraudRuleRepository extends JpaRepository<FraudRule, UUID> {
    List<FraudRule> findByIsEnabledTrue();
    Optional<FraudRule> findByRuleType(RuleType ruleType);
    boolean existsByName(String name);
}
