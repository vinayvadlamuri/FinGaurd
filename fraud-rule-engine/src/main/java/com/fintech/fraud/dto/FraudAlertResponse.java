package com.fintech.fraud.dto;

import com.fintech.fraud.model.enums.AlertStatus;
import com.fintech.fraud.model.enums.FraudSeverity;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record FraudAlertResponse(
    UUID id,
    UUID transactionRecordId,
    UUID fraudRuleId,
    String ruleName,
    FraudSeverity severity,
    AlertStatus status,
    BigDecimal score,
    String reason,
    String evidence,
    String customerId,
    String accountId,
    String reviewerNotes,
    LocalDateTime reviewedAt,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
