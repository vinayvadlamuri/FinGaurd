package com.fintech.delivery.dto;

import com.fintech.delivery.model.enums.StatementPeriod;
import com.fintech.delivery.model.enums.StatementStatus;
import java.time.LocalDateTime;
import java.util.UUID;

public record StatementResponse(
    UUID id, String customerId, String accountId,
    String originalFilename, long fileSize, String contentType, String checksum,
    StatementPeriod periodType, LocalDateTime periodStart, LocalDateTime periodEnd,
    StatementStatus status, String description, LocalDateTime createdAt, LocalDateTime updatedAt
) {}
