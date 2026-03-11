package com.fintech.fraud.dto;

import java.util.List;

public record EvaluationResult(
    String transactionId,
    String customerId,
    String accountId,
    double totalScore,
    boolean isFlagged,
    int alertsCreated,
    List<RuleResult> ruleResults
) {}
