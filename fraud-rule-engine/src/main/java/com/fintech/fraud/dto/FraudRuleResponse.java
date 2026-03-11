package com.fintech.fraud.dto;

import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import java.time.LocalDateTime;
import java.util.UUID;

public record FraudRuleResponse(UUID id, String name, RuleType ruleType, String description,
    FraudSeverity severity, boolean isEnabled, String parameters, LocalDateTime createdAt) {}
