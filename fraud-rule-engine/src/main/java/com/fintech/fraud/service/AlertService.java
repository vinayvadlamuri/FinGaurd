package com.fintech.fraud.service;

import com.fintech.fraud.dto.*;
import com.fintech.fraud.model.FraudAlert;
import com.fintech.fraud.model.enums.AlertStatus;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.repository.FraudAlertRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class AlertService {
    private final FraudAlertRepository alertRepository;

    @Transactional(readOnly = true)
    public Page<FraudAlertResponse> listAlerts(AlertStatus status, FraudSeverity severity,
            String customerId, String accountId, LocalDateTime startDate, LocalDateTime endDate,
            int page, int pageSize) {
        Specification<FraudAlert> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (severity != null) predicates.add(cb.equal(root.get("severity"), severity));
            if (customerId != null) predicates.add(cb.equal(root.get("customerId"), customerId));
            if (accountId != null) predicates.add(cb.equal(root.get("accountId"), accountId));
            if (startDate != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), startDate));
            if (endDate != null) predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), endDate));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return alertRepository.findAll(spec, PageRequest.of(page - 1, pageSize, Sort.by("createdAt").descending()))
            .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Optional<FraudAlertResponse> findById(UUID id) {
        return alertRepository.findById(id).map(this::toResponse);
    }

    @Transactional
    public Optional<FraudAlertResponse> reviewAlert(UUID id, AlertReviewRequest req) {
        return alertRepository.findById(id).map(alert -> {
            alert.setStatus(req.status());
            alert.setReviewerNotes(req.reviewerNotes());
            alert.setReviewedAt(LocalDateTime.now());
            return toResponse(alertRepository.save(alert));
        });
    }

    @Transactional(readOnly = true)
    public FraudStatsResponse getStats() {
        long total = alertRepository.count();
        long open = alertRepository.countByStatus(AlertStatus.OPEN);
        long confirmed = alertRepository.countByStatus(AlertStatus.CONFIRMED_FRAUD);
        long falsePos = alertRepository.countByStatus(AlertStatus.FALSE_POSITIVE);

        Map<String, Long> bySeverity = alertRepository.countBySeverity().stream()
            .collect(Collectors.toMap(r -> r[0].toString(), r -> (Long) r[1]));
        Map<String, Long> byRuleType = alertRepository.countByRuleType().stream()
            .collect(Collectors.toMap(r -> r[0].toString(), r -> (Long) r[1]));

        double fraudRate = total > 0 ? Math.round(confirmed * 100.0 / total * 100) / 100.0 : 0.0;
        return new FraudStatsResponse(total, open, confirmed, falsePos, bySeverity, byRuleType, fraudRate);
    }

    private FraudAlertResponse toResponse(FraudAlert a) {
        return new FraudAlertResponse(a.getId(),
            a.getTransactionRecord().getId(), a.getFraudRule().getId(),
            a.getFraudRule().getName(), a.getSeverity(), a.getStatus(),
            a.getScore(), a.getReason(), a.getEvidence(),
            a.getCustomerId(), a.getAccountId(),
            a.getReviewerNotes(), a.getReviewedAt(), a.getCreatedAt(), a.getUpdatedAt());
    }
}
