package com.fintech.fraud.service;

import com.fintech.fraud.dto.FraudRuleCreateRequest;
import com.fintech.fraud.dto.FraudRuleResponse;
import com.fintech.fraud.model.FraudRule;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import com.fintech.fraud.repository.FraudRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class RuleManagementService {
    private final FraudRuleRepository ruleRepository;

    @Transactional(readOnly = true)
    public List<FraudRuleResponse> listRules() {
        return ruleRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Optional<FraudRuleResponse> findById(UUID id) {
        return ruleRepository.findById(id).map(this::toResponse);
    }

    @Transactional
    public FraudRuleResponse createRule(FraudRuleCreateRequest req) {
        FraudRule rule = FraudRule.builder()
            .name(req.name()).ruleType(req.ruleType())
            .description(req.description()).severity(req.severity())
            .build();
        return toResponse(ruleRepository.save(rule));
    }

    @Transactional
    public Optional<FraudRuleResponse> toggleRule(UUID id, boolean enabled) {
        return ruleRepository.findById(id).map(rule -> {
            rule.setEnabled(enabled);
            return toResponse(ruleRepository.save(rule));
        });
    }

    @Transactional
    public void seedDefaultRules() {
        List<Object[]> defaults = List.of(
            new Object[]{"High Amount Transaction", RuleType.HIGH_AMOUNT,
                "Flags transactions above threshold or far above account average", FraudSeverity.HIGH},
            new Object[]{"Transaction Velocity", RuleType.VELOCITY,
                "Flags excessive transaction frequency within a time window", FraudSeverity.HIGH},
            new Object[]{"Suspicious Round Amount", RuleType.ROUND_NUMBER,
                "Flags suspiciously round transaction amounts", FraudSeverity.LOW},
            new Object[]{"Off-Hours High Value", RuleType.OFF_HOURS,
                "Flags high-value transactions between midnight and 5am", FraudSeverity.MEDIUM},
            new Object[]{"Duplicate Transaction", RuleType.DUPLICATE,
                "Flags identical transactions to same merchant within a short window", FraudSeverity.CRITICAL}
        );
        for (Object[] d : defaults) {
            String name = (String) d[0];
            if (!ruleRepository.existsByName(name)) {
                ruleRepository.save(FraudRule.builder()
                    .name(name).ruleType((RuleType) d[1])
                    .description((String) d[2]).severity((FraudSeverity) d[3]).build());
            }
        }
    }

    private FraudRuleResponse toResponse(FraudRule r) {
        return new FraudRuleResponse(r.getId(), r.getName(), r.getRuleType(), r.getDescription(),
            r.getSeverity(), r.isEnabled(), r.getParameters(), r.getCreatedAt());
    }
}
