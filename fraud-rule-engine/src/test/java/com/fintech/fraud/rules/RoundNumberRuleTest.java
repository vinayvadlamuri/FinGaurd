package com.fintech.fraud.rules;

import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.model.enums.RuleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RoundNumberRuleTest {

    private RoundNumberRule rule;
    private static final LocalDateTime NOW = LocalDateTime.of(2024, 6, 15, 14, 0);

    @BeforeEach
    void setUp() {
        // Default props: roundNumberThreshold = 500.0
        rule = new RoundNumberRule(new FraudRulesProperties());
    }

    private TransactionInput txn(double amount) {
        return new TransactionInput("T1", "C1", "A1", BigDecimal.valueOf(amount),
                "USD", "Shop", null, null, null, NOW, null);
    }

    private RuleContext ctx(double amount) {
        return RuleContext.builder().transaction(txn(amount)).recentTransactions(List.of()).build();
    }

    /** amount < roundNumberThreshold (500) → not triggered (below-threshold branch) */
    @Test
    void belowThreshold_notTriggered() {
        var result = rule.evaluate(ctx(100.0));

        assertThat(result.triggered()).isFalse();
        assertThat(result.score()).isEqualTo(0.0);
        assertThat(result.reason()).contains("below");
        assertThat(getRuleType(result)).isEqualTo(RuleType.ROUND_NUMBER);
    }

    /** amount % 1000 == 0 && amount >= 1000 → triggered with score 50 (thousands branch) */
    @Test
    void exactThousands_triggeredWithScore50() {
        var result = rule.evaluate(ctx(2000.0));

        assertThat(result.triggered()).isTrue();
        assertThat(result.score()).isEqualTo(50.0);
        assertThat(result.reason()).contains("thousands");
        assertThat(result.evidence()).containsKey("roundness");
        assertThat(result.evidence().get("roundness")).isEqualTo("thousands");
    }

    /** amount % 100 == 0 && amount >= 500 (but not thousands) → triggered with score 35 (hundreds branch) */
    @Test
    void exactHundreds_triggeredWithScore35() {
        // 500: not a multiple of 1000, but is a multiple of 100 and >= 500
        var result = rule.evaluate(ctx(500.0));

        assertThat(result.triggered()).isTrue();
        assertThat(result.score()).isEqualTo(35.0);
        assertThat(result.reason()).contains("hundreds");
        assertThat(result.evidence()).containsKey("roundness");
        assertThat(result.evidence().get("roundness")).isEqualTo("hundreds");
    }

    /** amount >= threshold but not round → not triggered (not-round branch) */
    @Test
    void aboveThresholdButNotRound_notTriggered() {
        var result = rule.evaluate(ctx(567.89));

        assertThat(result.triggered()).isFalse();
        assertThat(result.reason()).contains("not suspiciously round");
    }

    /** Verify getRuleName() and getRuleType() for interface contract */
    @Test
    void ruleMetadata_isCorrect() {
        assertThat(rule.getRuleName()).isEqualTo("Suspicious Round Amount");
        assertThat(rule.getRuleType()).isEqualTo(RuleType.ROUND_NUMBER);
    }

    private RuleType getRuleType(com.fintech.fraud.dto.RuleResult r) {
        return r.ruleType();
    }
}
