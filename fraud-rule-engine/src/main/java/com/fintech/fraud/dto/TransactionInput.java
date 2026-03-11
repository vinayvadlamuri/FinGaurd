package com.fintech.fraud.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public record TransactionInput(
    @NotBlank String transactionId,
    @NotBlank String customerId,
    @NotBlank String accountId,
    @NotNull @Positive BigDecimal amount,
    String currency,
    String merchantName,
    String merchantCategory,
    String category,
    String countryCode,
    @NotNull LocalDateTime transactionDate,
    Map<String, Object> metadata
) {
    public TransactionInput {
        if (currency == null) currency = "USD";
    }
}
