package com.fintech.fraud.rules;

import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.RuleResult;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.Map;
import java.util.OptionalDouble;

@Component @RequiredArgsConstructor
public class HighAmountRule implements FraudRuleStrategy {
    private final FraudRulesProperties props;

    @Override public RuleType getRuleType() { return RuleType.HIGH_AMOUNT; }
    @Override public String getRuleName() { return "High Amount Transaction"; }

    @Override
    public RuleResult evaluate(RuleContext ctx) {
        double amount = ctx.getTransaction().amount().doubleValue();
        double threshold = props.getHighAmountThreshold();

        if (amount >= threshold) {
            double score = Math.min(100.0, 75.0 + (amount / threshold - 1) * 10);
            return triggered(score,
                String.format("Amount $%.2f exceeds threshold $%.2f", amount, threshold),
                Map.of("amount", amount, "threshold", threshold, "excess", amount - threshold));
        }

        if (!ctx.getRecentTransactions().isEmpty()) {
            OptionalDouble avg = ctx.getRecentTransactions().stream()
                .mapToDouble(t -> t.amount().doubleValue()).average();
            if (avg.isPresent() && avg.getAsDouble() > 0 && amount > avg.getAsDouble() * 5 && amount > 1000) {
                return triggered(60.0,
                    String.format("Amount $%.2f is %.1fx above account average $%.2f", amount, amount / avg.getAsDouble(), avg.getAsDouble()),
                    Map.of("amount", amount, "accountAverage", avg.getAsDouble(), "ratio", amount / avg.getAsDouble()));
            }
        }
        return notTriggered(String.format("Amount $%.2f within normal range", amount));
    }

    private RuleResult triggered(double score, String reason, Map<String, Object> evidence) {
        return new RuleResult(getRuleName(), getRuleType(), true, FraudSeverity.HIGH, score, reason, evidence);
    }
    private RuleResult notTriggered(String reason) {
        return new RuleResult(getRuleName(), getRuleType(), false, FraudSeverity.LOW, 0, reason, null);
    }
}
