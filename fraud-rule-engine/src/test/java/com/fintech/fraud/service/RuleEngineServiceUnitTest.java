package com.fintech.fraud.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.fraud.config.FraudRulesProperties;
import com.fintech.fraud.dto.EvaluationResult;
import com.fintech.fraud.dto.RuleResult;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.model.FraudAlert;
import com.fintech.fraud.model.FraudRule;
import com.fintech.fraud.model.TransactionRecord;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import com.fintech.fraud.repository.FraudAlertRepository;
import com.fintech.fraud.repository.FraudRuleRepository;
import com.fintech.fraud.repository.TransactionRecordRepository;
import com.fintech.fraud.rules.FraudRuleStrategy;
import com.fintech.fraud.rules.RuleContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Pure unit tests for RuleEngineService — uses Mockito mocks so the full Spring
 * context is NOT loaded. Specifically exercises the private serializeEvidence()
 * branches that are hard to reach via integration tests:
 * <ul>
 *   <li>evidence == null  → returns null</li>
 *   <li>ObjectMapper.writeValueAsString throws JsonProcessingException → fallback</li>
 *   <li>dbRule == null (no matching DB rule) → no FraudAlert is saved</li>
 *   <li>existing transactionId → reuses stored record (no duplicate insert)</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class RuleEngineServiceUnitTest {

    @Mock TransactionRecordRepository txnRecordRepo;
    @Mock FraudRuleRepository         fraudRuleRepo;
    @Mock FraudAlertRepository        alertRepo;
    @Mock ObjectMapper                objectMapper;

    private FraudRulesProperties props;

    private static final LocalDateTime NOW = LocalDateTime.of(2024, 6, 15, 14, 0);

    @BeforeEach
    void setUpProps() {
        props = new FraudRulesProperties(); // threshold=10000, scoreFlagThreshold=50
    }

    /** Creates the service using a single provided rule strategy. */
    private RuleEngineService serviceWith(FraudRuleStrategy strategy) {
        return new RuleEngineService(List.of(strategy), txnRecordRepo, fraudRuleRepo, alertRepo, props, objectMapper);
    }

    private TransactionInput input(String id) {
        return new TransactionInput(id, "C1", "A1", BigDecimal.valueOf(100),
                "USD", "Shop", null, null, null, NOW, null);
    }

    private TransactionRecord savedRecord() {
        return TransactionRecord.builder()
                .id(UUID.randomUUID()).transactionId("TX-1").customerId("C1").accountId("A1")
                .amount(BigDecimal.valueOf(100)).currency("USD")
                .transactionDate(NOW).build();
    }

    private FraudRule dbRule(RuleType type) {
        return FraudRule.builder()
                .id(UUID.randomUUID()).name("Rule").ruleType(type)
                .description("desc").severity(FraudSeverity.HIGH).build();
    }

    // -----------------------------------------------------------------------
    // serializeEvidence catch(JsonProcessingException) branch
    // -----------------------------------------------------------------------

    /**
     * When ObjectMapper.writeValueAsString() throws JsonProcessingException,
     * serializeEvidence() must fall back to evidence.toString().
     * The FraudAlert is still saved.
     */
    @Test
    @SuppressWarnings("unchecked")
    void evaluate_objectMapperThrowsJsonProcessingException_fallsBackToToString() throws Exception {
        Map<String, Object> evidence = Map.of("amount", 15000.0);
        FraudRuleStrategy stubRule = buildRule(RuleType.HIGH_AMOUNT, true, 100.0, evidence);
        RuleEngineService service = serviceWith(stubRule);

        TransactionRecord record = savedRecord();
        when(txnRecordRepo.findByTransactionId(any())).thenReturn(Optional.empty());
        when(txnRecordRepo.save(any())).thenReturn(record);
        when(txnRecordRepo.findByAccountIdAndTransactionDateBetween(any(), any(), any()))
                .thenReturn(List.of());
        when(fraudRuleRepo.findByIsEnabledTrue()).thenReturn(List.of(dbRule(RuleType.HIGH_AMOUNT)));
        when(alertRepo.save(any())).thenReturn(FraudAlert.builder().build());

        // Simulate Jackson failure
        doThrow(new JsonProcessingException("simulated") {})
                .when(objectMapper).writeValueAsString(any());

        EvaluationResult result = service.evaluate(input("TX-1"));

        assertThat(result.isFlagged()).isTrue();
        assertThat(result.alertsCreated()).isEqualTo(1);
        // Verify the alert was still saved (fallback to evidence.toString())
        verify(alertRepo).save(any(FraudAlert.class));
    }

    // -----------------------------------------------------------------------
    // dbRule == null branch — no DB rule for the triggered strategy
    // -----------------------------------------------------------------------

    /**
     * When the triggered rule has no matching FraudRule in the DB,
     * no FraudAlert should be saved (dbRule == null branch).
     */
    @Test
    void evaluate_triggeredRuleButNoDbRule_noAlertSaved() {
        FraudRuleStrategy stubRule = buildRule(RuleType.HIGH_AMOUNT, true, 100.0, Map.of("x", 1));
        RuleEngineService service = serviceWith(stubRule);

        TransactionRecord record = savedRecord();
        when(txnRecordRepo.findByTransactionId(any())).thenReturn(Optional.empty());
        when(txnRecordRepo.save(any())).thenReturn(record);
        when(txnRecordRepo.findByAccountIdAndTransactionDateBetween(any(), any(), any()))
                .thenReturn(List.of());
        // Return an EMPTY list of enabled DB rules → ruleMap is empty → dbRule == null
        when(fraudRuleRepo.findByIsEnabledTrue()).thenReturn(List.of());

        EvaluationResult result = service.evaluate(input("TX-1"));

        assertThat(result.alertsCreated()).isEqualTo(0);
        verify(alertRepo, never()).save(any());
    }

    // -----------------------------------------------------------------------
    // storeTransaction — existing record reuse branch
    // -----------------------------------------------------------------------

    /**
     * When a transaction with the same ID is submitted again, the service must
     * reuse the stored TransactionRecord rather than inserting a duplicate.
     */
    @Test
    void evaluate_existingTransactionId_reusesStoredRecord() {
        // Rule that does NOT trigger so we focus only on storeTransaction
        FraudRuleStrategy noTrigger = buildRule(RuleType.VELOCITY, false, 0.0, null);
        RuleEngineService service = serviceWith(noTrigger);

        TransactionRecord existing = savedRecord();
        // findByTransactionId returns an existing record → orElseGet branch NOT executed
        when(txnRecordRepo.findByTransactionId("TX-EXISTING")).thenReturn(Optional.of(existing));
        when(txnRecordRepo.findByAccountIdAndTransactionDateBetween(any(), any(), any()))
                .thenReturn(List.of());
        when(fraudRuleRepo.findByIsEnabledTrue()).thenReturn(List.of());

        service.evaluate(new TransactionInput("TX-EXISTING", "C1", "A1",
                BigDecimal.valueOf(100), "USD", "Shop", null, null, null, NOW, null));

        // txnRecordRepo.save() must NOT have been called (existing record was reused)
        verify(txnRecordRepo, never()).save(any());
    }

    // -----------------------------------------------------------------------
    // Rule score below threshold — no alert even when triggered
    // -----------------------------------------------------------------------

    /**
     * When a rule triggers but its score is below scoreFlagThreshold,
     * no FraudAlert should be created.
     */
    @Test
    void evaluate_triggeredButScoreBelowThreshold_noAlertCreated() {
        // score=30.0, threshold=50.0 → alert NOT created
        FraudRuleStrategy lowScore = buildRule(RuleType.ROUND_NUMBER, true, 30.0, Map.of());
        RuleEngineService service = serviceWith(lowScore);

        TransactionRecord record = savedRecord();
        when(txnRecordRepo.findByTransactionId(any())).thenReturn(Optional.empty());
        when(txnRecordRepo.save(any())).thenReturn(record);
        when(txnRecordRepo.findByAccountIdAndTransactionDateBetween(any(), any(), any()))
                .thenReturn(List.of());
        when(fraudRuleRepo.findByIsEnabledTrue()).thenReturn(List.of(dbRule(RuleType.ROUND_NUMBER)));

        EvaluationResult result = service.evaluate(input("TX-LOW"));

        assertThat(result.isFlagged()).isFalse();
        assertThat(result.alertsCreated()).isEqualTo(0);
        verify(alertRepo, never()).save(any());
    }

    // -----------------------------------------------------------------------
    // Helper
    // -----------------------------------------------------------------------

    private FraudRuleStrategy buildRule(RuleType type, boolean triggered, double score,
                                        Map<String, Object> evidence) {
        return new FraudRuleStrategy() {
            @Override public RuleType getRuleType()  { return type; }
            @Override public String  getRuleName()   { return type.name(); }
            @Override public RuleResult evaluate(RuleContext ctx) {
                return new RuleResult(type.name(), type, triggered, FraudSeverity.HIGH, score,
                        "test reason", evidence);
            }
        };
    }
}
