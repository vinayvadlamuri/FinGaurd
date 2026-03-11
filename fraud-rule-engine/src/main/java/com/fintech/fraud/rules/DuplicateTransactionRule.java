package com.fintech.fraud.rules;

import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.RuleResult;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component @RequiredArgsConstructor
public class DuplicateTransactionRule implements FraudRuleStrategy {
    private final FraudRulesProperties props;

    @Override public RuleType getRuleType() { return RuleType.DUPLICATE; }
    @Override public String getRuleName() { return "Duplicate Transaction"; }

    @Override
    public RuleResult evaluate(RuleContext ctx) {
        TransactionInput current = ctx.getTransaction();
        int windowMinutes = props.getDuplicateWindowMinutes();

        List<TransactionInput> duplicates = ctx.getRecentTransactions().stream()
            .filter(t -> {
                boolean sameAmount = current.amount().subtract(t.amount()).abs().doubleValue() < 0.01;
                boolean sameMerchant = Objects.equals(current.merchantName(), t.merchantName());
                long minutesDiff = Math.abs(ChronoUnit.MINUTES.between(t.transactionDate(), current.transactionDate()));
                return sameAmount && sameMerchant && minutesDiff <= windowMinutes;
            }).toList();

        if (!duplicates.isEmpty()) {
            return new RuleResult(getRuleName(), getRuleType(), true, FraudSeverity.CRITICAL, 90.0,
                String.format("Potential duplicate: %d similar transaction(s) within %d minutes",
                    duplicates.size(), windowMinutes),
                Map.of("duplicateCount", duplicates.size(), "windowMinutes", windowMinutes,
                    "amount", current.amount(), "merchant", current.merchantName() != null ? current.merchantName() : "N/A"));
        }
        return new RuleResult(getRuleName(), getRuleType(), false, FraudSeverity.LOW, 0,
            "No duplicate transactions detected", null);
    }
}
