package com.fintech.fraud.service;

import com.fintech.fraud.dto.EvaluationResult;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.repository.FraudAlertRepository;
import com.fintech.fraud.repository.TransactionRecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full-stack integration tests for RuleEngineService using an in-memory H2 database.
 * AppStartupRunner seeds the 5 default FraudRule rows before any test runs.
 * Each test is @Transactional so DB state is rolled back after each method.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RuleEngineServiceIntegrationTest {

    @Autowired RuleEngineService          ruleEngineService;
    @Autowired TransactionRecordRepository txnRecordRepository;
    @Autowired FraudAlertRepository        alertRepository;

    private TransactionInput input(String id, double amount, int hour) {
        return new TransactionInput(id, "CUST-1", "ACC-1",
                BigDecimal.valueOf(amount), "USD", "Merchant", null, null, null,
                LocalDateTime.of(2024, 6, 15, hour, 0), null);
    }

    /** Small amount during business hours → no rules trigger, no alerts created */
    @Test
    void evaluate_lowAmountBusinessHours_noAlerts() {
        EvaluationResult result = ruleEngineService.evaluate(input("TXN-SAFE", 100.0, 14));

        assertThat(result.transactionId()).isEqualTo("TXN-SAFE");
        assertThat(result.isFlagged()).isFalse();
        assertThat(result.alertsCreated()).isEqualTo(0);
        // TransactionRecord must have been stored
        assertThat(txnRecordRepository.findByTransactionId("TXN-SAFE")).isPresent();
    }

    /**
     * Amount >= 10 000 (highAmountThreshold) during business hours.
     * HighAmountRule MUST trigger and create at least one alert.
     */
    @Test
    void evaluate_highAmount_atLeastOneAlertCreated() {
        // 15001 is deliberately not a round number so only HighAmountRule fires
        EvaluationResult result = ruleEngineService.evaluate(input("TXN-HIGH", 15001.0, 14));

        assertThat(result.isFlagged()).isTrue();
        assertThat(result.alertsCreated()).isGreaterThanOrEqualTo(1);
        assertThat(alertRepository.count()).isGreaterThanOrEqualTo(1);
        // The HighAmountRule result must appear in ruleResults
        assertThat(result.ruleResults())
                .anyMatch(r -> r.triggered() && r.ruleType().name().equals("HIGH_AMOUNT"));
    }

    /**
     * Submitting the same transactionId twice must reuse the stored TransactionRecord
     * (storeTransaction orElse branch vs orElseGet branch).
     */
    @Test
    void evaluate_sameTransactionIdTwice_reusesExistingRecord() {
        ruleEngineService.evaluate(input("TXN-DUP", 100.0, 14));
        long countAfterFirst = txnRecordRepository.count();

        ruleEngineService.evaluate(input("TXN-DUP", 100.0, 14)); // same ID
        long countAfterSecond = txnRecordRepository.count();

        // No new TransactionRecord should have been inserted
        assertThat(countAfterSecond).isEqualTo(countAfterFirst);
    }

    /**
     * Off-hours + high amount → OffHoursRule triggers.
     * Hour=2, amount=2000 → isOffHours=true, exceedsThreshold=true → creates alert.
     */
    @Test
    void evaluate_offHoursHighAmount_offHoursRuleTriggered() {
        EvaluationResult result = ruleEngineService.evaluate(input("TXN-OFFHOURS", 2000.0, 2));

        assertThat(result.ruleResults())
                .anyMatch(r -> r.triggered() && r.ruleType().name().equals("OFF_HOURS"));
    }

    /** All rule results are present in the response (one per registered strategy) */
    @Test
    void evaluate_alwaysReturnsAllRuleResults() {
        EvaluationResult result = ruleEngineService.evaluate(input("TXN-ALL-RULES", 50.0, 10));

        // 5 rule strategies are registered: HIGH_AMOUNT, VELOCITY, ROUND_NUMBER, OFF_HOURS, DUPLICATE
        assertThat(result.ruleResults()).hasSize(5);
    }
}
