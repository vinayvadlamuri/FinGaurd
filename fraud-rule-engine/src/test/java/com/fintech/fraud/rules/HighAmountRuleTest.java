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

class HighAmountRuleTest {

    private HighAmountRule rule;

    @BeforeEach
    void setUp() {
        // Default props: highAmountThreshold = 10000.0
        FraudRulesProperties props = new FraudRulesProperties();
        rule = new HighAmountRule(props);
    }

    private TransactionInput txn(double amount) {
        return new TransactionInput("T1", "C1", "A1", BigDecimal.valueOf(amount),
                "USD", "Shop", null, null, null, LocalDateTime.of(2024, 6, 15, 14, 0), null);
    }

    /** amount < threshold AND no recent transactions → not triggered */
    @Test
    void belowThreshold_noRecent_notTriggered() {
        var result = rule.evaluate(
                RuleContext.builder().transaction(txn(500)).recentTransactions(List.of()).build());

        assertThat(result.triggered()).isFalse();
        assertThat(result.reason()).contains("within normal range");
    }

    /** amount >= threshold → triggered, score formula: min(100, 75 + (amount/threshold - 1) * 10) */
    @Test
    void aboveThreshold_triggered() {
        var result = rule.evaluate(
                RuleContext.builder().transaction(txn(15000)).recentTransactions(List.of()).build());

        assertThat(result.triggered()).isTrue();
        assertThat(result.score()).isGreaterThanOrEqualTo(75.0);
        assertThat(result.severity()).isEqualTo(FraudSeverity.HIGH);
        assertThat(result.evidence()).containsKeys("amount", "threshold", "excess");
    }

    /** amount > 5x account average AND amount > 1000 → triggered with score 60 */
    @Test
    void farAboveAccountAverage_triggered() {
        // avg = 100, current = 2000 → 2000 > 500 (5×100) AND 2000 > 1000
        List<TransactionInput> recent = List.of(txn(100), txn(100), txn(100), txn(100), txn(100));
        var result = rule.evaluate(
                RuleContext.builder().transaction(txn(2000)).recentTransactions(recent).build());

        assertThat(result.triggered()).isTrue();
        assertThat(result.score()).isEqualTo(60.0);
        assertThat(result.evidence()).containsKey("accountAverage");
    }

    /** recent transactions present BUT amount NOT > 5x avg → not triggered (covers the false branch) */
    @Test
    void recentTransactionsPresent_amountBelowFiveXAvg_notTriggered() {
        // avg = 100, current = 200 → 200 < 500 (5×100) → not triggered
        List<TransactionInput> recent = List.of(txn(100), txn(100), txn(100));
        var result = rule.evaluate(
                RuleContext.builder().transaction(txn(200)).recentTransactions(recent).build());

        assertThat(result.triggered()).isFalse();
    }

    /** recent transactions present, amount > 5x avg BUT amount <= 1000 → not triggered */
    @Test
    void farAboveAvgButAmountNotExceeds1000_notTriggered() {
        // avg = 10, current = 800 → 800 > 50 (5×10) but 800 <= 1000 → not triggered
        List<TransactionInput> recent = List.of(txn(10), txn(10), txn(10));
        var result = rule.evaluate(
                RuleContext.builder().transaction(txn(800)).recentTransactions(recent).build());

        assertThat(result.triggered()).isFalse();
    }

    /** Verify rule metadata */
    @Test
    void ruleMetadata_isCorrect() {
        assertThat(rule.getRuleName()).isEqualTo("High Amount Transaction");
        assertThat(rule.getRuleType()).isEqualTo(RuleType.HIGH_AMOUNT);
    }
}
