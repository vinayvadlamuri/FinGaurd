package com.fintech.aggregation.dto;
import com.fintech.aggregation.model.enums.DataSource;
import java.math.BigDecimal; import java.time.LocalDateTime; import java.util.UUID;
public record AccountResponse(UUID id, UUID customerId, String accountNumber, String accountType,
    String currency, BigDecimal balance, DataSource source, LocalDateTime createdAt) {}
