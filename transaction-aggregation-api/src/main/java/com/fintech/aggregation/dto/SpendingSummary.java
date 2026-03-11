package com.fintech.aggregation.dto;
import java.math.BigDecimal; import java.util.List;
public record SpendingSummary(BigDecimal totalSpending, BigDecimal totalIncome,
    BigDecimal net, int transactionCount, List<CategorySummary> categories) {}
