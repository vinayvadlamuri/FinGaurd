package com.fintech.aggregation.service;

import com.fintech.aggregation.dto.*;
import com.fintech.aggregation.model.Transaction;
import com.fintech.aggregation.model.enums.TransactionCategory;
import com.fintech.aggregation.model.enums.TransactionType;
import com.fintech.aggregation.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class AggregationService {
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public SpendingSummary getSpendingSummary(UUID accountId) {
        List<Transaction> txns = accountId != null
            ? transactionRepository.findByAccountId(accountId)
            : transactionRepository.findAll();

        List<Transaction> debits = txns.stream().filter(t -> t.getTransactionType() == TransactionType.DEBIT).toList();
        List<Transaction> credits = txns.stream().filter(t -> t.getTransactionType() == TransactionType.CREDIT).toList();
        BigDecimal totalSpending = debits.stream().map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalIncome = credits.stream().map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<TransactionCategory, List<Transaction>> byCat = debits.stream().collect(Collectors.groupingBy(Transaction::getCategory));
        List<CategorySummary> categories = byCat.entrySet().stream().map(e -> {
            List<Transaction> group = e.getValue();
            BigDecimal total = group.stream().map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avg = group.isEmpty() ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(group.size()), 2, RoundingMode.HALF_UP);
            double pct = totalSpending.compareTo(BigDecimal.ZERO) > 0
                ? total.multiply(BigDecimal.valueOf(100)).divide(totalSpending, 2, RoundingMode.HALF_UP).doubleValue() : 0.0;
            return new CategorySummary(e.getKey(), total, group.size(), avg, pct);
        }).sorted(Comparator.comparing(CategorySummary::totalAmount).reversed()).toList();

        return new SpendingSummary(totalSpending, totalIncome, totalIncome.subtract(totalSpending), debits.size(), categories);
    }

    @Transactional(readOnly = true)
    public List<MonthlyTrend> getMonthlyTrends(UUID accountId) {
        List<Transaction> txns = accountId != null
            ? transactionRepository.findByAccountId(accountId)
            : transactionRepository.findAll();

        record YM(int year, int month) {}
        Map<YM, Map<TransactionType, BigDecimal>> grouped = txns.stream().collect(
            Collectors.groupingBy(t -> new YM(t.getTransactionDate().getYear(), t.getTransactionDate().getMonthValue()),
            Collectors.groupingBy(Transaction::getTransactionType,
                Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add))));

        return grouped.entrySet().stream().map(e -> {
            BigDecimal spending = e.getValue().getOrDefault(TransactionType.DEBIT, BigDecimal.ZERO);
            BigDecimal income = e.getValue().getOrDefault(TransactionType.CREDIT, BigDecimal.ZERO);
            long count = txns.stream().filter(t -> t.getTransactionDate().getYear() == e.getKey().year()
                && t.getTransactionDate().getMonthValue() == e.getKey().month()).count();
            return new MonthlyTrend(e.getKey().year(), e.getKey().month(), spending, income, (int) count);
        }).sorted(Comparator.comparing(MonthlyTrend::year).thenComparing(MonthlyTrend::month)).toList();
    }

    @Transactional(readOnly = true)
    public List<MerchantSummary> getTopMerchants(UUID accountId, int limit) {
        List<Transaction> txns = accountId != null
            ? transactionRepository.findByAccountId(accountId)
            : transactionRepository.findAll();
        return txns.stream()
            .filter(t -> t.getTransactionType() == TransactionType.DEBIT && t.getMerchantName() != null)
            .collect(Collectors.groupingBy(t -> t.getMerchantName() + "|" + t.getCategory().name()))
            .entrySet().stream().map(e -> {
                List<Transaction> group = e.getValue();
                BigDecimal total = group.stream().map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                return new MerchantSummary(group.get(0).getMerchantName(), total, group.size(), group.get(0).getCategory());
            }).sorted(Comparator.comparing(MerchantSummary::totalAmount).reversed()).limit(limit).toList();
    }
}
