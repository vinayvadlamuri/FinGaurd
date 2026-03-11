package com.fintech.fraud.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.fraud.dto.EvaluationResult;
import com.fintech.fraud.dto.RuleResult;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.model.enums.RuleType;
import com.fintech.fraud.service.RuleEngineService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EvaluationController.class)
class EvaluationControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean  RuleEngineService ruleEngineService;

    private TransactionInput validInput() {
        return new TransactionInput("TXN-001", "C1", "A1",
                BigDecimal.valueOf(500), "USD", "Shop", null, null, null,
                LocalDateTime.of(2024, 6, 15, 14, 0), null);
    }

    private EvaluationResult noFraudResult() {
        return new EvaluationResult("TXN-001", "C1", "A1", 0.0, false, 0, List.of());
    }

    /** POST /evaluate with valid body → 200 OK with evaluation result */
    @Test
    void evaluate_validInput_returns200WithResult() throws Exception {
        when(ruleEngineService.evaluate(any())).thenReturn(noFraudResult());

        mockMvc.perform(post("/api/v1/transactions/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validInput())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionId").value("TXN-001"))
                .andExpect(jsonPath("$.isFlagged").value(false))
                .andExpect(jsonPath("$.alertsCreated").value(0));
    }

    /** POST /evaluate with fraud detected → 200 with isFlagged=true */
    @Test
    void evaluate_fraudDetected_returnsIsFlagged() throws Exception {
        RuleResult ruleResult = new RuleResult("High Amount", RuleType.HIGH_AMOUNT,
                true, FraudSeverity.HIGH, 85.0, "Exceeds threshold", Map.of("amount", 15000.0));
        EvaluationResult flaggedResult = new EvaluationResult(
                "TXN-001", "C1", "A1", 85.0, true, 1, List.of(ruleResult));

        when(ruleEngineService.evaluate(any())).thenReturn(flaggedResult);

        mockMvc.perform(post("/api/v1/transactions/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validInput())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isFlagged").value(true))
                .andExpect(jsonPath("$.alertsCreated").value(1))
                .andExpect(jsonPath("$.ruleResults[0].triggered").value(true));
    }

    /**
     * POST /evaluate with blank transactionId → 400 Bad Request.
     * Exercises GlobalExceptionHandler.handleValidation().
     */
    @Test
    void evaluate_blankTransactionId_returns400WithValidationErrors() throws Exception {
        String badBody = """
                {
                  "transactionId": "",
                  "customerId": "C1",
                  "accountId": "A1",
                  "amount": 100,
                  "transactionDate": "2024-06-15T14:00:00"
                }
                """;

        mockMvc.perform(post("/api/v1/transactions/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Validation failed"))
                .andExpect(jsonPath("$.errors.transactionId").exists());
    }

    /**
     * POST /evaluate with missing required fields → 400 covering multiple validation errors.
     * Also exercises GlobalExceptionHandler.handleValidation() with multiple fields.
     */
    @Test
    void evaluate_missingRequiredFields_returns400() throws Exception {
        String emptyBody = "{}";

        mockMvc.perform(post("/api/v1/transactions/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emptyBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("/errors/validation"));
    }

    /**
     * POST /evaluate when service throws RuntimeException → 500.
     * Exercises GlobalExceptionHandler.handleGeneral().
     */
    @Test
    void evaluate_serviceThrowsRuntimeException_returns500() throws Exception {
        when(ruleEngineService.evaluate(any()))
                .thenThrow(new RuntimeException("Unexpected DB failure"));

        mockMvc.perform(post("/api/v1/transactions/evaluate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validInput())))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
                .andExpect(jsonPath("$.type").value("/errors/internal"));
    }
}
