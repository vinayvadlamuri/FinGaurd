package com.fintech.fraud.rules;

import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.RuleResult;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component @RequiredArgsConstructor
public class RoundNumberRule implements FraudRuleStrategy {
    private final FraudRulesProperties props;

    @Override public RuleType getRuleType() { return RuleType.ROUND_NUMBER; }
    @Override public String getRuleName() { return "Suspicious Round Amount"; }

    @Override
    public RuleResult evaluate(RuleContext ctx) {
        double amount = ctx.getTransaction().amount().doubleValue();
        if (amount < props.getRoundNumberThreshold()) {
            return notTriggered("Amount below round-number threshold");
        }
        if (amount % 1000 == 0 && amount >= 1000) {
            return triggered(50.0, String.format("Suspiciously round amount: $%.0f (exact thousands)", amount),
                Map.of("amount", amount, "roundness", "thousands"));
        }
        if (amount % 100 == 0 && amount >= 500) {
            return triggered(35.0, String.format("Suspiciously round amount: $%.0f (exact hundreds)", amount),
                Map.of("amount", amount, "roundness", "hundreds"));
        }
        return notTriggered("Amount not suspiciously round");
    }

    private RuleResult triggered(double score, String reason, Map<String, Object> evidence) {
        return new RuleResult(getRuleName(), getRuleType(), true, FraudSeverity.LOW, score, reason, evidence);
    }
    private RuleResult notTriggered(String reason) {
        return new RuleResult(getRuleName(), getRuleType(), false, FraudSeverity.LOW, 0, reason, null);
    }
}
