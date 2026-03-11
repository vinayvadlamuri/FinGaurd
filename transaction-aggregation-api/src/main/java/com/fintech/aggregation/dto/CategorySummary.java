package com.fintech.aggregation.dto;
import com.fintech.aggregation.model.enums.TransactionCategory;
import java.math.BigDecimal;
public record CategorySummary(TransactionCategory category, BigDecimal totalAmount,
    int transactionCount, BigDecimal averageAmount, double percentage) {}
