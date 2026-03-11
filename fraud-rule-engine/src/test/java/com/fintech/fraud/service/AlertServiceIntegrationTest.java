package com.fintech.fraud.service;

import com.fintech.fraud.dto.AlertReviewRequest;
import com.fintech.fraud.dto.FraudAlertResponse;
import com.fintech.fraud.dto.FraudStatsResponse;
import com.fintech.fraud.model.FraudAlert;
import com.fintech.fraud.model.FraudRule;
import com.fintech.fraud.model.TransactionRecord;
import com.fintech.fraud.model.enums.AlertStatus;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.repository.FraudAlertRepository;
import com.fintech.fraud.repository.FraudRuleRepository;
import com.fintech.fraud.repository.TransactionRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for AlertService using H2.
 * Each test is @Transactional so state rolls back after every method.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AlertServiceIntegrationTest {

    @Autowired AlertService               alertService;
    @Autowired FraudAlertRepository       alertRepo;
    @Autowired FraudRuleRepository        ruleRepo;
    @Autowired TransactionRecordRepository txnRepo;

    private FraudRule       seededRule;
    private TransactionRecord seededTxn;

    @BeforeEach
    void seedData() {
        // AppStartupRunner already seeded the default rules; grab the first one
        seededRule = ruleRepo.findAll().get(0);

        seededTxn = txnRepo.save(TransactionRecord.builder()
                .transactionId("TXN-" + UUID.randomUUID())
                .customerId("CUST-1").accountId("ACC-1")
                .amount(BigDecimal.valueOf(15000))
                .currency("USD").merchantName("TestMerchant")
                .transactionDate(LocalDateTime.of(2024, 6, 15, 14, 0))
                .build());
    }

    private FraudAlert saveAlert(AlertStatus status) {
        return alertRepo.save(FraudAlert.builder()
                .transactionRecord(seededTxn).fraudRule(seededRule)
                .severity(FraudSeverity.HIGH).status(status)
                .score(BigDecimal.valueOf(85.0))
                .reason("Test reason").customerId("CUST-1").accountId("ACC-1")
                .build());
    }

    // -----------------------------------------------------------------------
    // listAlerts
    // -----------------------------------------------------------------------

    /** listAlerts with all null filters → returns all alerts */
    @Test
    void listAlerts_noFilters_returnsAll() {
        saveAlert(AlertStatus.OPEN);
        saveAlert(AlertStatus.CONFIRMED_FRAUD);

        Page<FraudAlertResponse> page = alertService.listAlerts(
                null, null, null, null, null, null, 1, 50);

        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    /** listAlerts with status filter → returns only matching alerts (covers status != null branch) */
    @Test
    void listAlerts_withStatusFilter_returnsOnlyMatching() {
        saveAlert(AlertStatus.OPEN);
        saveAlert(AlertStatus.CONFIRMED_FRAUD);

        Page<FraudAlertResponse> page = alertService.listAlerts(
                AlertStatus.OPEN, null, null, null, null, null, 1, 50);

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).status()).isEqualTo(AlertStatus.OPEN);
    }

    /** listAlerts with severity filter → covers severity != null branch */
    @Test
    void listAlerts_withSeverityFilter_returnsOnlyMatching() {
        saveAlert(AlertStatus.OPEN); // severity=HIGH (from saveAlert)

        Page<FraudAlertResponse> page = alertService.listAlerts(
                null, FraudSeverity.HIGH, null, null, null, null, 1, 50);

        assertThat(page.getTotalElements()).isGreaterThanOrEqualTo(1);
    }

    /** listAlerts with customerId filter → covers customerId != null branch */
    @Test
    void listAlerts_withCustomerIdFilter() {
        saveAlert(AlertStatus.OPEN);

        Page<FraudAlertResponse> page = alertService.listAlerts(
                null, null, "CUST-1", null, null, null, 1, 50);

        assertThat(page.getTotalElements()).isGreaterThanOrEqualTo(1);
    }

    /** listAlerts with accountId filter → covers accountId != null branch */
    @Test
    void listAlerts_withAccountIdFilter() {
        saveAlert(AlertStatus.OPEN);

        Page<FraudAlertResponse> page = alertService.listAlerts(
                null, null, null, "ACC-1", null, null, 1, 50);

        assertThat(page.getTotalElements()).isGreaterThanOrEqualTo(1);
    }

    /** listAlerts with startDate filter → covers startDate != null branch */
    @Test
    void listAlerts_withStartDateFilter() {
        saveAlert(AlertStatus.OPEN);
        LocalDateTime start = LocalDateTime.of(2024, 1, 1, 0, 0);

        Page<FraudAlertResponse> page = alertService.listAlerts(
                null, null, null, null, start, null, 1, 50);

        assertThat(page.getTotalElements()).isGreaterThanOrEqualTo(1);
    }

    /** listAlerts with endDate filter → covers endDate != null branch */
    @Test
    void listAlerts_withEndDateFilter() {
        saveAlert(AlertStatus.OPEN);
        LocalDateTime end = LocalDateTime.of(2099, 12, 31, 23, 59);

        Page<FraudAlertResponse> page = alertService.listAlerts(
                null, null, null, null, null, end, 1, 50);

        assertThat(page.getTotalElements()).isGreaterThanOrEqualTo(1);
    }

    // -----------------------------------------------------------------------
    // findById
    // -----------------------------------------------------------------------

    @Test
    void findById_found_returnsResponse() {
        FraudAlert alert = saveAlert(AlertStatus.OPEN);

        Optional<FraudAlertResponse> result = alertService.findById(alert.getId());

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(alert.getId());
        assertThat(result.get().status()).isEqualTo(AlertStatus.OPEN);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        Optional<FraudAlertResponse> result = alertService.findById(UUID.randomUUID());

        assertThat(result).isEmpty();
    }

    // -----------------------------------------------------------------------
    // reviewAlert
    // -----------------------------------------------------------------------

    @Test
    void reviewAlert_found_updatesStatusAndNotes() {
        FraudAlert alert = saveAlert(AlertStatus.OPEN);
        AlertReviewRequest req = new AlertReviewRequest(AlertStatus.CONFIRMED_FRAUD, "Analyst confirmed");

        Optional<FraudAlertResponse> result = alertService.reviewAlert(alert.getId(), req);

        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(AlertStatus.CONFIRMED_FRAUD);
        assertThat(result.get().reviewerNotes()).isEqualTo("Analyst confirmed");
        assertThat(result.get().reviewedAt()).isNotNull();
    }

    @Test
    void reviewAlert_notFound_returnsEmpty() {
        AlertReviewRequest req = new AlertReviewRequest(AlertStatus.FALSE_POSITIVE, null);

        Optional<FraudAlertResponse> result = alertService.reviewAlert(UUID.randomUUID(), req);

        assertThat(result).isEmpty();
    }

    // -----------------------------------------------------------------------
    // getStats — both fraudRate branches
    // -----------------------------------------------------------------------

    /**
     * No alerts in DB → total=0 → fraudRate=0.0 (the ternary false branch).
     */
    @Test
    void getStats_noAlerts_fraudRateIsZero() {
        // Ensure no alerts exist in this transactional scope
        alertRepo.deleteAll();

        FraudStatsResponse stats = alertService.getStats();

        assertThat(stats.totalAlerts()).isEqualTo(0);
        assertThat(stats.fraudRate()).isEqualTo(0.0);
    }

    /**
     * total > 0 with some confirmed → fraudRate > 0 (the ternary true branch).
     */
    @Test
    void getStats_withAlerts_fraudRateCalculated() {
        alertRepo.deleteAll();
        saveAlert(AlertStatus.OPEN);
        saveAlert(AlertStatus.CONFIRMED_FRAUD);

        FraudStatsResponse stats = alertService.getStats();

        assertThat(stats.totalAlerts()).isEqualTo(2);
        assertThat(stats.openAlerts()).isEqualTo(1);
        assertThat(stats.confirmedFraud()).isEqualTo(1);
        // fraudRate = Math.round(1 * 100.0 / 2 * 100) / 100.0 = 50.0
        assertThat(stats.fraudRate()).isEqualTo(50.0);
        assertThat(stats.alertsBySeverity()).containsKey("HIGH");
        assertThat(stats.alertsByRuleType()).isNotEmpty();
    }
}
