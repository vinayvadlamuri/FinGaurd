package com.fintech.fraud.dto;

import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import java.util.Map;

public record RuleResult(
    String ruleName,
    RuleType ruleType,
    boolean triggered,
    FraudSeverity severity,
    double score,
    String reason,
    Map<String, Object> evidence
) {}
