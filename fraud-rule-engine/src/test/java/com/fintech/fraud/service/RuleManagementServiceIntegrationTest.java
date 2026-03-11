package com.fintech.fraud.service;

import com.fintech.fraud.dto.FraudRuleCreateRequest;
import com.fintech.fraud.dto.FraudRuleResponse;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import com.fintech.fraud.repository.FraudRuleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for RuleManagementService using H2.
 * AppStartupRunner has already seeded the 5 default rules at context startup.
 * Each test is @Transactional so changes roll back after each method.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RuleManagementServiceIntegrationTest {

    @Autowired RuleManagementService ruleManagementService;
    @Autowired FraudRuleRepository   ruleRepo;

    // -----------------------------------------------------------------------
    // listRules
    // -----------------------------------------------------------------------

    @Test
    void listRules_returnsAllSeededRules() {
        List<FraudRuleResponse> rules = ruleManagementService.listRules();

        // AppStartupRunner seeded 5 default rules
        assertThat(rules).hasSize(5);
        assertThat(rules).extracting(FraudRuleResponse::ruleType)
                .containsExactlyInAnyOrder(
                        RuleType.HIGH_AMOUNT, RuleType.VELOCITY, RuleType.ROUND_NUMBER,
                        RuleType.OFF_HOURS, RuleType.DUPLICATE);
    }

    // -----------------------------------------------------------------------
    // findById
    // -----------------------------------------------------------------------

    @Test
    void findById_found_returnsResponse() {
        UUID existingId = ruleRepo.findAll().get(0).getId();

        Optional<FraudRuleResponse> result = ruleManagementService.findById(existingId);

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(existingId);
    }

    @Test
    void findById_notFound_returnsEmpty() {
        Optional<FraudRuleResponse> result = ruleManagementService.findById(UUID.randomUUID());

        assertThat(result).isEmpty();
    }

    // -----------------------------------------------------------------------
    // createRule
    // -----------------------------------------------------------------------

    @Test
    void createRule_persistsAndReturnsNewRule() {
        FraudRuleCreateRequest req = new FraudRuleCreateRequest(
                "Custom Geo Rule", RuleType.CUSTOM,
                "Flags cross-border transactions", FraudSeverity.MEDIUM);

        FraudRuleResponse created = ruleManagementService.createRule(req);

        assertThat(created.id()).isNotNull();
        assertThat(created.name()).isEqualTo("Custom Geo Rule");
        assertThat(created.ruleType()).isEqualTo(RuleType.CUSTOM);
        assertThat(created.severity()).isEqualTo(FraudSeverity.MEDIUM);
        assertThat(created.isEnabled()).isTrue();
        assertThat(ruleRepo.count()).isEqualTo(6); // 5 default + 1 new
    }

    // -----------------------------------------------------------------------
    // toggleRule
    // -----------------------------------------------------------------------

    @Test
    void toggleRule_disable_setsEnabledFalse() {
        UUID id = ruleRepo.findAll().get(0).getId();

        Optional<FraudRuleResponse> result = ruleManagementService.toggleRule(id, false);

        assertThat(result).isPresent();
        assertThat(result.get().isEnabled()).isFalse();
    }

    @Test
    void toggleRule_enable_setsEnabledTrue() {
        UUID id = ruleRepo.findAll().get(0).getId();

        // First disable
        ruleManagementService.toggleRule(id, false);
        // Then re-enable
        Optional<FraudRuleResponse> result = ruleManagementService.toggleRule(id, true);

        assertThat(result).isPresent();
        assertThat(result.get().isEnabled()).isTrue();
    }

    @Test
    void toggleRule_notFound_returnsEmpty() {
        Optional<FraudRuleResponse> result = ruleManagementService.toggleRule(UUID.randomUUID(), false);

        assertThat(result).isEmpty();
    }

    // -----------------------------------------------------------------------
    // seedDefaultRules — both branches of existsByName check
    // -----------------------------------------------------------------------

    /**
     * Deleting all rules and calling seedDefaultRules() covers the
     * `!existsByName(name) == true` branch (new rule inserted).
     * Calling it again covers the `== false` branch (rule already exists → skip).
     */
    @Test
    void seedDefaultRules_firstCallInsertsAllFive_secondCallIsIdempotent() {
        // Delete all so the existsByName → false branch is covered
        ruleRepo.deleteAll();
        assertThat(ruleRepo.count()).isEqualTo(0);

        // First call: all 5 are new → inserted (true branch)
        ruleManagementService.seedDefaultRules();
        assertThat(ruleRepo.count()).isEqualTo(5);

        // Second call: all 5 already exist → skipped (false branch)
        ruleManagementService.seedDefaultRules();
        assertThat(ruleRepo.count()).isEqualTo(5);
    }
}
