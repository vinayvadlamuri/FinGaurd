package com.fintech.fraud.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.fraud.dto.FraudRuleCreateRequest;
import com.fintech.fraud.dto.FraudRuleResponse;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import com.fintech.fraud.service.RuleManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FraudRuleController.class)
class FraudRuleControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean  RuleManagementService ruleManagementService;

    private FraudRuleResponse sampleRule(UUID id) {
        return new FraudRuleResponse(id, "High Amount", RuleType.HIGH_AMOUNT,
                "Flags high amounts", FraudSeverity.HIGH, true, null,
                LocalDateTime.of(2024, 6, 15, 10, 0));
    }

    /** GET /fraud/rules → 200 with list of all rules */
    @Test
    void listRules_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(ruleManagementService.listRules()).thenReturn(List.of(sampleRule(id)));

        mockMvc.perform(get("/api/v1/fraud/rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].ruleType").value("HIGH_AMOUNT"));
    }

    /** GET /fraud/rules with empty list → 200 empty array */
    @Test
    void listRules_empty_returns200EmptyArray() throws Exception {
        when(ruleManagementService.listRules()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/fraud/rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    /** GET /fraud/rules/{id} → 404 when not found */
    @Test
    void getById_notFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(ruleManagementService.findById(id)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/fraud/rules/{id}", id))
                .andExpect(status().isNotFound());
    }

    /** POST /fraud/rules with valid body → 201 Created */
    @Test
    void createRule_valid_returns201() throws Exception {
        UUID id = UUID.randomUUID();
        FraudRuleCreateRequest req = new FraudRuleCreateRequest(
                "Custom Rule", RuleType.CUSTOM, "A custom rule", FraudSeverity.MEDIUM);
        FraudRuleResponse created = new FraudRuleResponse(id, "Custom Rule", RuleType.CUSTOM,
                "A custom rule", FraudSeverity.MEDIUM, true, null,
                LocalDateTime.of(2024, 6, 15, 10, 0));
        when(ruleManagementService.createRule(any())).thenReturn(created);

        mockMvc.perform(post("/api/v1/fraud/rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.ruleType").value("CUSTOM"));
    }

    /** POST /fraud/rules with blank name → 400 validation error */
    @Test
    void createRule_blankName_returns400() throws Exception {
        String badBody = """
                {
                  "name": "",
                  "ruleType": "CUSTOM",
                  "description": "A rule",
                  "severity": "LOW"
                }
                """;

        mockMvc.perform(post("/api/v1/fraud/rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation failed"));
    }

    /** POST /fraud/rules with missing ruleType → 400 */
    @Test
    void createRule_missingRuleType_returns400() throws Exception {
        String badBody = """
                {
                  "name": "My Rule",
                  "description": "desc",
                  "severity": "LOW"
                }
                """;

        mockMvc.perform(post("/api/v1/fraud/rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isBadRequest());
    }

    /** PATCH /fraud/rules/{id}/enable → 404 when not found */
    @Test
    void enableRule_notFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(ruleManagementService.toggleRule(id, true)).thenReturn(Optional.empty());

        mockMvc.perform(patch("/api/v1/fraud/rules/{id}/enable", id))
                .andExpect(status().isNotFound());
    }


    /** PATCH /fraud/rules/{id}/disable → 404 when not found */
    @Test
    void disableRule_notFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(ruleManagementService.toggleRule(id, false)).thenReturn(Optional.empty());

        mockMvc.perform(patch("/api/v1/fraud/rules/{id}/disable", id))
                .andExpect(status().isNotFound());
    }
}
