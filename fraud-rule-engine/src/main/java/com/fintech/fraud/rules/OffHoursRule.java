package com.fintech.fraud.rules;

import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.RuleResult;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component @RequiredArgsConstructor
public class OffHoursRule implements FraudRuleStrategy {
    private final FraudRulesProperties props;

    @Override public RuleType getRuleType() { return RuleType.OFF_HOURS; }
    @Override public String getRuleName() { return "Off-Hours High Value Transaction"; }

    @Override
    public RuleResult evaluate(RuleContext ctx) {
        int hour = ctx.getTransaction().transactionDate().getHour();
        double amount = ctx.getTransaction().amount().doubleValue();
        boolean isOffHours = hour >= props.getOffHoursStart() && hour < props.getOffHoursEnd();
        boolean exceedsThreshold = amount >= props.getOffHoursAmountThreshold();

        if (isOffHours && exceedsThreshold) {
            return new RuleResult(getRuleName(), getRuleType(), true, FraudSeverity.MEDIUM, 55.0,
                String.format("High-value transaction ($%.2f) at %02d:00 (off-hours: %02d:00-%02d:00)",
                    amount, hour, props.getOffHoursStart(), props.getOffHoursEnd()),
                Map.of("hour", hour, "amount", amount, "threshold", props.getOffHoursAmountThreshold()));
        }
        return new RuleResult(getRuleName(), getRuleType(), false, FraudSeverity.LOW, 0,
            "Not an off-hours high-value transaction", null);
    }
}
