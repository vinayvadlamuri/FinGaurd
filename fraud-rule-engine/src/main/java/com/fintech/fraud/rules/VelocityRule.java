package com.fintech.fraud.rules;

import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.RuleResult;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Component @RequiredArgsConstructor
public class VelocityRule implements FraudRuleStrategy {
    private final FraudRulesProperties props;

    @Override public RuleType getRuleType() { return RuleType.VELOCITY; }
    @Override public String getRuleName() { return "Transaction Velocity"; }

    @Override
    public RuleResult evaluate(RuleContext ctx) {
        LocalDateTime txnTime = ctx.getTransaction().transactionDate();
        int windowMinutes = props.getVelocityWindowMinutes();
        int maxTxns = props.getVelocityMaxTransactions();

        List<TransactionInput> inWindow = ctx.getRecentTransactions().stream()
            .filter(t -> Math.abs(ChronoUnit.MINUTES.between(t.transactionDate(), txnTime)) <= windowMinutes)
            .toList();

        int count = inWindow.size() + 1;
        if (count > maxTxns) {
            double score = Math.min(100.0, 80.0 + (count - maxTxns) * 2);
            double totalAmount = inWindow.stream().mapToDouble(t -> t.amount().doubleValue()).sum()
                + ctx.getTransaction().amount().doubleValue();
            return new RuleResult(getRuleName(), getRuleType(), true, FraudSeverity.HIGH, score,
                String.format("%d transactions in %d minutes (max: %d)", count, windowMinutes, maxTxns),
                Map.of("transactionCount", count, "windowMinutes", windowMinutes, "maxAllowed", maxTxns, "totalAmount", totalAmount));
        }
        return new RuleResult(getRuleName(), getRuleType(), false, FraudSeverity.LOW, 0,
            String.format("%d transactions in window — within limits", count), null);
    }
}
