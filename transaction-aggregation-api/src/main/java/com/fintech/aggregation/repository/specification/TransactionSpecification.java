package com.fintech.aggregation.repository.specification;

import com.fintech.aggregation.model.Transaction;
import com.fintech.aggregation.model.enums.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class TransactionSpecification {
    private TransactionSpecification() {}

    public static Specification<Transaction> withFilters(UUID accountId, TransactionCategory category,
            DataSource source, TransactionType transactionType,
            LocalDateTime startDate, LocalDateTime endDate,
            BigDecimal minAmount, BigDecimal maxAmount) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (accountId != null) predicates.add(cb.equal(root.get("account").get("id"), accountId));
            if (category != null) predicates.add(cb.equal(root.get("category"), category));
            if (source != null) predicates.add(cb.equal(root.get("source"), source));
            if (transactionType != null) predicates.add(cb.equal(root.get("transactionType"), transactionType));
            if (startDate != null) predicates.add(cb.greaterThanOrEqualTo(root.get("transactionDate"), startDate));
            if (endDate != null) predicates.add(cb.lessThanOrEqualTo(root.get("transactionDate"), endDate));
            if (minAmount != null) predicates.add(cb.greaterThanOrEqualTo(root.get("amount"), minAmount));
            if (maxAmount != null) predicates.add(cb.lessThanOrEqualTo(root.get("amount"), maxAmount));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
