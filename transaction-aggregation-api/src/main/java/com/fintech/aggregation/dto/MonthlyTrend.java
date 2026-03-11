package com.fintech.aggregation.dto;
import java.math.BigDecimal;
public record MonthlyTrend(int year, int month, BigDecimal totalSpending,
    BigDecimal totalIncome, int transactionCount) {}
