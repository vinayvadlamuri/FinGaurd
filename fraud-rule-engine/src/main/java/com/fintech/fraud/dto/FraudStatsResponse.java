package com.fintech.fraud.dto;

import java.util.Map;

public record FraudStatsResponse(
    long totalAlerts,
    long openAlerts,
    long confirmedFraud,
    long falsePositives,
    Map<String, Long> alertsBySeverity,
    Map<String, Long> alertsByRuleType,
    double fraudRate
) {}
