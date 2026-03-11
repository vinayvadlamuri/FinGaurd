package com.fintech.fraud.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.fraud.dto.AlertReviewRequest;
import com.fintech.fraud.dto.FraudAlertResponse;
import com.fintech.fraud.dto.FraudStatsResponse;
import com.fintech.fraud.model.enums.AlertStatus;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.service.AlertService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FraudAlertController.class)
class FraudAlertControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean  AlertService alertService;

    private FraudAlertResponse sampleAlert(UUID id) {
        return new FraudAlertResponse(
                id, UUID.randomUUID(), UUID.randomUUID(),
                "High Amount", FraudSeverity.HIGH, AlertStatus.OPEN,
                BigDecimal.valueOf(85.0), "Exceeds threshold", "{\"amount\":15000}",
                "C1", "A1", null, null,
                LocalDateTime.of(2024, 6, 15, 14, 0),
                LocalDateTime.of(2024, 6, 15, 14, 0));
    }

    /** GET /fraud/alerts with no query params → 200 with page of alerts */
    @Test
    void listAlerts_noFilters_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        var page = new PageImpl<>(List.of(sampleAlert(id)), PageRequest.of(0, 50), 1);
        when(alertService.listAlerts(any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/fraud/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].status").value("OPEN"));
    }

    /** GET /fraud/alerts with all filters → covers all non-null branches in AlertService spec */
    @Test
    void listAlerts_allFilters_returns200() throws Exception {
        var page = new PageImpl<FraudAlertResponse>(List.of(), PageRequest.of(0, 10), 0);
        when(alertService.listAlerts(any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/fraud/alerts")
                        .param("status", "OPEN")
                        .param("severity", "HIGH")
                        .param("customerId", "C1")
                        .param("accountId", "A1")
                        .param("startDate", "2024-06-01T00:00:00")
                        .param("endDate",   "2024-06-30T23:59:59")
                        .param("page", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    /** GET /fraud/alerts/stats → 200 with fraud stats */
    @Test
    void stats_returns200() throws Exception {
        var stats = new FraudStatsResponse(10L, 5L, 2L, 1L,
                Map.of("HIGH", 3L), Map.of("HIGH_AMOUNT", 2L), 20.0);
        when(alertService.getStats()).thenReturn(stats);

        mockMvc.perform(get("/api/v1/fraud/alerts/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAlerts").value(10))
                .andExpect(jsonPath("$.fraudRate").value(20.0));
    }

    /** GET /fraud/alerts/{id} → 200 when found */
    @Test
    void getById_found_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(alertService.findById(id)).thenReturn(Optional.of(sampleAlert(id)));

        mockMvc.perform(get("/api/v1/fraud/alerts/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    /** GET /fraud/alerts/{id} → 404 when not found */
    @Test
    void getById_notFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(alertService.findById(id)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/fraud/alerts/{id}", id))
                .andExpect(status().isNotFound());
    }

    /** PUT /fraud/alerts/{id}/review → 200 when found and updated */
    @Test
    void review_found_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        FraudAlertResponse reviewed = sampleAlert(id);
        when(alertService.reviewAlert(eq(id), any())).thenReturn(Optional.of(reviewed));

        AlertReviewRequest req = new AlertReviewRequest(AlertStatus.CONFIRMED_FRAUD, "Confirmed by analyst");

        mockMvc.perform(put("/api/v1/fraud/alerts/{id}/review", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    /** PUT /fraud/alerts/{id}/review → 404 when alert not found */
    @Test
    void review_notFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(alertService.reviewAlert(eq(id), any())).thenReturn(Optional.empty());

        AlertReviewRequest req = new AlertReviewRequest(AlertStatus.FALSE_POSITIVE, null);

        mockMvc.perform(put("/api/v1/fraud/alerts/{id}/review", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
    }

    /** PUT /fraud/alerts/{id}/review with null status → 400 (validation) */
    @Test
    void review_nullStatus_returns400() throws Exception {
        UUID id = UUID.randomUUID();
        String badBody = "{\"status\": null}";

        mockMvc.perform(put("/api/v1/fraud/alerts/{id}/review", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isBadRequest());
    }
}
