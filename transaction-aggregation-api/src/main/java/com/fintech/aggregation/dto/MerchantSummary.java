package com.fintech.aggregation.dto;
import com.fintech.aggregation.model.enums.TransactionCategory;
import java.math.BigDecimal;
public record MerchantSummary(String merchantName, BigDecimal totalAmount,
    int transactionCount, TransactionCategory category) {}
