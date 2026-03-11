package com.fintech.fraud.dto;

import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FraudRuleCreateRequest(
    @NotBlank String name,
    @NotNull RuleType ruleType,
    @NotBlank String description,
    @NotNull FraudSeverity severity
) {}
