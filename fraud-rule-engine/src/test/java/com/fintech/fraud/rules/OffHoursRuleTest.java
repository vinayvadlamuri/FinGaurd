package com.fintech.fraud.rules;

import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OffHoursRuleTest {

    private OffHoursRule rule;

    @BeforeEach
    void setUp() {
        // Default props: offHoursStart=0, offHoursEnd=5, offHoursAmountThreshold=1000.0
        rule = new OffHoursRule(new FraudRulesProperties());
    }

    private TransactionInput txn(int hour, double amount) {
        return new TransactionInput("T1", "C1", "A1", BigDecimal.valueOf(amount),
                "USD", "Shop", null, null, null,
                LocalDateTime.of(2024, 6, 15, hour, 30), null);
    }

    private RuleContext ctx(int hour, double amount) {
        return RuleContext.builder().transaction(txn(hour, amount)).recentTransactions(List.of()).build();
    }

    /** hour in [0,5) AND amount >= threshold → isOffHours=true, exceedsThreshold=true → triggered */
    @Test
    void offHoursAndHighAmount_triggered() {
        var result = rule.evaluate(ctx(2, 2000.0));

        assertThat(result.triggered()).isTrue();
        assertThat(result.severity()).isEqualTo(FraudSeverity.MEDIUM);
        assertThat(result.score()).isEqualTo(55.0);
        assertThat(result.reason()).contains("off-hours");
        assertThat(result.evidence()).containsKey("hour");
        assertThat(result.evidence()).containsKey("amount");
    }

    /** hour outside [0,5) → isOffHours=false → not triggered regardless of amount */
    @Test
    void businessHours_notTriggered() {
        var result = rule.evaluate(ctx(14, 5000.0));

        assertThat(result.triggered()).isFalse();
        assertThat(result.score()).isEqualTo(0.0);
        assertThat(result.reason()).contains("Not an off-hours");
    }

    /** hour in off-hours but amount < threshold → exceedsThreshold=false → not triggered */
    @Test
    void offHoursButLowAmount_notTriggered() {
        var result = rule.evaluate(ctx(3, 100.0));

        assertThat(result.triggered()).isFalse();
    }

    /** Boundary: hour=0 (exactly at offHoursStart) → isOffHours=true */
    @Test
    void hourAtOffHoursStart_triggers() {
        var result = rule.evaluate(ctx(0, 2000.0));

        assertThat(result.triggered()).isTrue();
    }

    /** Boundary: hour=5 (exactly at offHoursEnd) → isOffHours=false (exclusive upper bound) */
    @Test
    void hourAtOffHoursEnd_notTriggered() {
        var result = rule.evaluate(ctx(5, 2000.0));

        assertThat(result.triggered()).isFalse();
    }

    /** Verify rule metadata */
    @Test
    void ruleMetadata_isCorrect() {
        assertThat(rule.getRuleName()).isEqualTo("Off-Hours High Value Transaction");
        assertThat(rule.getRuleType()).isEqualTo(RuleType.OFF_HOURS);
    }
}
