package com.fintech.fraud.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.EvaluationResult;
import com.fintech.fraud.dto.RuleResult;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.model.FraudAlert;
import com.fintech.fraud.model.FraudRule;
import com.fintech.fraud.model.TransactionRecord;
import com.fintech.fraud.repository.FraudAlertRepository;
import com.fintech.fraud.repository.FraudRuleRepository;
import com.fintech.fraud.repository.TransactionRecordRepository;
import com.fintech.fraud.rules.FraudRuleStrategy;
import com.fintech.fraud.rules.RuleContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor @Slf4j
public class RuleEngineService {
    private final List<FraudRuleStrategy> rules;
    private final TransactionRecordRepository transactionRecordRepository;
    private final FraudRuleRepository fraudRuleRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final FraudRulesProperties props;
    private final ObjectMapper objectMapper;

    @Transactional
    public EvaluationResult evaluate(TransactionInput input) {
        TransactionRecord record = storeTransaction(input);
        List<TransactionInput> recent = getRecentTransactions(input.accountId(), input.transactionDate());
        List<TransactionInput> context = recent.stream()
            .filter(t -> !t.transactionId().equals(input.transactionId())).toList();

        RuleContext ruleContext = RuleContext.builder().transaction(input).recentTransactions(context).build();
        Map<String, FraudRule> ruleMap = fraudRuleRepository.findByIsEnabledTrue().stream()
            .collect(Collectors.toMap(r -> r.getRuleType().name(), r -> r));

        List<RuleResult> results = new ArrayList<>();
        int alertsCreated = 0;
        double maxScore = 0.0;

        for (FraudRuleStrategy strategy : rules) {
            RuleResult result = strategy.evaluate(ruleContext);
            results.add(result);

            if (result.triggered() && result.score() >= props.getScoreFlagThreshold()) {
                maxScore = Math.max(maxScore, result.score());
                FraudRule dbRule = ruleMap.get(strategy.getRuleType().name());
                if (dbRule != null) {
                    FraudAlert alert = FraudAlert.builder()
                        .transactionRecord(record).fraudRule(dbRule)
                        .severity(result.severity())
                        .score(BigDecimal.valueOf(result.score()))
                        .reason(result.reason())
                        .evidence(serializeEvidence(result.evidence()))
                        .customerId(input.customerId()).accountId(input.accountId())
                        .build();
                    fraudAlertRepository.save(alert);
                    alertsCreated++;
                }
            }
        }

        return new EvaluationResult(input.transactionId(), input.customerId(), input.accountId(),
            maxScore, alertsCreated > 0, alertsCreated, results);
    }

    private TransactionRecord storeTransaction(TransactionInput input) {
        return transactionRecordRepository.findByTransactionId(input.transactionId()).orElseGet(() -> {
            TransactionRecord r = TransactionRecord.builder()
                .transactionId(input.transactionId()).customerId(input.customerId())
                .accountId(input.accountId()).amount(input.amount()).currency(input.currency())
                .merchantName(input.merchantName()).merchantCategory(input.merchantCategory())
                .category(input.category()).countryCode(input.countryCode())
                .transactionDate(input.transactionDate()).build();
            return transactionRecordRepository.save(r);
        });
    }

    private List<TransactionInput> getRecentTransactions(String accountId, LocalDateTime ref) {
        LocalDateTime from = ref.minusHours(24);
        return transactionRecordRepository.findByAccountIdAndTransactionDateBetween(accountId, from, ref).stream()
            .map(r -> new TransactionInput(r.getTransactionId(), r.getCustomerId(), r.getAccountId(),
                r.getAmount(), r.getCurrency(), r.getMerchantName(), r.getMerchantCategory(),
                r.getCategory(), r.getCountryCode(), r.getTransactionDate(), null))
            .toList();
    }

    private String serializeEvidence(Map<String, Object> evidence) {
        if (evidence == null) return null;
        try { return objectMapper.writeValueAsString(evidence); }
        catch (JsonProcessingException e) { return evidence.toString(); }
    }
}
