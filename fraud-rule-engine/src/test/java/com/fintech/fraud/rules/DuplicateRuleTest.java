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

class DuplicateRuleTest {

    private DuplicateTransactionRule rule;

    @BeforeEach
    void setUp() {
        // Default props: duplicateWindowMinutes=5
        rule = new DuplicateTransactionRule(new FraudRulesProperties());
    }

    private TransactionInput txn(String id, double amount, String merchant, LocalDateTime date) {
        return new TransactionInput(id, "C1", "A1", BigDecimal.valueOf(amount),
                "USD", merchant, null, null, null, date, null);
    }

    /** No recent transactions at all → not triggered */
    @Test
    void emptyRecentList_notTriggered() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);

        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn("T1", 100, "Shop A", now))
                .recentTransactions(List.of()).build());

        assertThat(result.triggered()).isFalse();
    }

    /** Same amount + same merchant + within window → CRITICAL duplicate detected */
    @Test
    void exactDuplicate_withinWindow_triggered() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);
        var dup = txn("T0", 100, "Shop A", now.minusMinutes(2));

        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn("T1", 100, "Shop A", now))
                .recentTransactions(List.of(dup)).build());

        assertThat(result.triggered()).isTrue();
        assertThat(result.score()).isGreaterThanOrEqualTo(90.0);
        assertThat(result.severity()).isEqualTo(FraudSeverity.CRITICAL);
        assertThat(result.evidence()).containsKey("duplicateCount");
    }

    /** Different amount, same merchant, within window → sameAmount=false → filter returns false */
    @Test
    void differentAmount_sameMerchantWithinWindow_notTriggered() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);
        // current=100, recent=200 → amounts differ by $100 > 0.01 → sameAmount=false
        var different = txn("T0", 200, "Shop A", now.minusMinutes(2));

        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn("T1", 100, "Shop A", now))
                .recentTransactions(List.of(different)).build());

        assertThat(result.triggered()).isFalse();
    }

    /** Same amount, different merchant, within window → sameMerchant=false → filter returns false */
    @Test
    void sameAmount_differentMerchant_withinWindow_notTriggered() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);
        var different = txn("T0", 100, "Shop B", now.minusMinutes(2));

        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn("T1", 100, "Shop A", now))
                .recentTransactions(List.of(different)).build());

        assertThat(result.triggered()).isFalse();
    }

    /** Same amount + same merchant but OUTSIDE window → minutesDiff > window → not triggered */
    @Test
    void sameAmountAndMerchant_outsideWindow_notTriggered() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);
        // window = 5 min, this tx is 10 min ago → minutesDiff=10 > 5
        var outsideWindow = txn("T0", 100, "Shop A", now.minusMinutes(10));

        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn("T1", 100, "Shop A", now))
                .recentTransactions(List.of(outsideWindow)).build());

        assertThat(result.triggered()).isFalse();
    }

    /** Null merchant name on both sides → Objects.equals(null, null)=true → still matches */
    @Test
    void nullMerchantName_sameAmountWithinWindow_triggered() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);
        var dup = txn("T0", 100, null, now.minusMinutes(1));

        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn("T1", 100, null, now))
                .recentTransactions(List.of(dup)).build());

        assertThat(result.triggered()).isTrue();
        // evidence should use "N/A" for null merchant
        assertThat(result.evidence().get("merchant")).isEqualTo("N/A");
    }

    /** Verify rule metadata */
    @Test
    void ruleMetadata_isCorrect() {
        assertThat(rule.getRuleName()).isEqualTo("Duplicate Transaction");
        assertThat(rule.getRuleType()).isEqualTo(RuleType.DUPLICATE);
    }
}
