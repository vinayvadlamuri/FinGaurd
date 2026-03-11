package com.fintech.fraud.rules;

import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.model.enums.RuleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class VelocityRuleTest {

    private VelocityRule rule;

    @BeforeEach
    void setUp() {
        // Default props: velocityWindowMinutes=60, velocityMaxTransactions=10
        rule = new VelocityRule(new FraudRulesProperties());
    }

    private TransactionInput txn(LocalDateTime date) {
        return new TransactionInput("T-" + date, "C1", "A1",
                BigDecimal.valueOf(100), "USD", null, null, null, null, date, null);
    }

    /** count (recent-in-window + 1) <= max → not triggered */
    @Test
    void withinLimit_notTriggered() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);
        // 3 transactions within window → count = 4 ≤ 10
        List<TransactionInput> recent = IntStream.range(0, 3)
                .mapToObj(i -> txn(now.minusMinutes(i * 5)))
                .toList();

        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn(now)).recentTransactions(recent).build());

        assertThat(result.triggered()).isFalse();
        assertThat(result.reason()).contains("within limits");
    }

    /** count > max → triggered */
    @Test
    void exceedsVelocity_triggered() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);
        // 12 recent in-window → count = 13 > 10 → triggered
        List<TransactionInput> recent = IntStream.range(1, 13)
                .mapToObj(i -> txn(now.minusMinutes(i * 3)))
                .toList();

        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn(now)).recentTransactions(recent).build());

        assertThat(result.triggered()).isTrue();
        assertThat(result.evidence()).containsKey("transactionCount");
        assertThat(result.evidence()).containsKey("totalAmount");
    }

    /** Transactions outside the velocity window are filtered out (covers filter λ false branch) */
    @Test
    void transactionsOutsideWindow_areFiltered_notCountedTowardVelocity() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);
        List<TransactionInput> recent = List.of(
                txn(now.minusMinutes(10)),  // in window
                txn(now.minusMinutes(30)),  // in window
                txn(now.minusMinutes(90)),  // OUTSIDE window (> 60 min)
                txn(now.minusMinutes(120)), // OUTSIDE window
                txn(now.minusMinutes(180))  // OUTSIDE window
        );
        // Only 2 in-window → count = 3 ≤ 10 → not triggered
        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn(now)).recentTransactions(recent).build());

        assertThat(result.triggered()).isFalse();
    }

    /** Score cap at 100 when count is very large */
    @Test
    void extremeVelocity_scoreCappedAt100() {
        LocalDateTime now = LocalDateTime.of(2024, 6, 15, 14, 0);
        // 50 transactions within window → score = min(100, 80 + (51-10)*2) = min(100, 162) = 100
        List<TransactionInput> recent = IntStream.range(1, 51)
                .mapToObj(i -> txn(now.minusMinutes(i)))
                .toList();

        var result = rule.evaluate(RuleContext.builder()
                .transaction(txn(now)).recentTransactions(recent).build());

        assertThat(result.triggered()).isTrue();
        assertThat(result.score()).isEqualTo(100.0);
    }

    /** Verify rule metadata */
    @Test
    void ruleMetadata_isCorrect() {
        assertThat(rule.getRuleName()).isEqualTo("Transaction Velocity");
        assertThat(rule.getRuleType()).isEqualTo(RuleType.VELOCITY);
    }
}
