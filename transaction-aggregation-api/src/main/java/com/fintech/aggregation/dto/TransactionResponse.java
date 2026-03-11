package com.fintech.aggregation.dto;
import com.fintech.aggregation.model.enums.*;
import java.math.BigDecimal; import java.time.LocalDateTime; import java.util.UUID;
public record TransactionResponse(UUID id, UUID accountId, String externalId, DataSource source,
    BigDecimal amount, String currency, TransactionType transactionType, TransactionStatus status,
    TransactionCategory category, String merchantName, String merchantCategoryCode,
    String description, LocalDateTime transactionDate, LocalDateTime createdAt, LocalDateTime updatedAt) {}
