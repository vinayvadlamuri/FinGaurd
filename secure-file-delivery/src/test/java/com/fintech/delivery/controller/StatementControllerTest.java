package com.fintech.delivery.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintech.delivery.dto.*;
import com.fintech.delivery.model.enums.StatementPeriod;
import com.fintech.delivery.model.enums.StatementStatus;
import com.fintech.delivery.service.StatementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StatementController.class)
class StatementControllerTest {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean StatementService statementService;

    // -------------------------------------------------------
    // GET /api/v1/statements
    // -------------------------------------------------------

    @Test
    void listStatements_empty_ok() throws Exception {
        when(statementService.listStatements(any(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(new PagedResponse<>(0L, 1, 20, 0, List.of()));
        mockMvc.perform(get("/api/v1/statements"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void listStatements_withFilters_ok() throws Exception {
        var stmt = sampleStatement(UUID.randomUUID());
        when(statementService.listStatements(eq("CUST-001"), eq("ACC-001"), eq(StatementPeriod.MONTHLY),
                eq(StatementStatus.ACTIVE), eq(1), anyInt()))
            .thenReturn(new PagedResponse<>(1L, 1, 20, 1, List.of(stmt)));

        mockMvc.perform(get("/api/v1/statements")
                .param("customerId", "CUST-001")
                .param("accountId", "ACC-001")
                .param("periodType", "MONTHLY")
                .param("status", "ACTIVE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(1))
            .andExpect(jsonPath("$.items[0].customerId").value("CUST-001"));
    }

    @Test
    void listStatements_pageSizeCappedAt100() throws Exception {
        when(statementService.listStatements(any(), any(), any(), any(), eq(1), eq(100)))
            .thenReturn(new PagedResponse<>(0L, 1, 100, 0, List.of()));

        // request pageSize=999 — controller caps at 100
        mockMvc.perform(get("/api/v1/statements").param("pageSize", "999"))
            .andExpect(status().isOk());
    }

    // -------------------------------------------------------
    // GET /api/v1/statements/{id}
    // -------------------------------------------------------

    @Test
    void getStatement_notFound_404() throws Exception {
        when(statementService.findById(any(), any())).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/v1/statements/" + UUID.randomUUID()))
            .andExpect(status().isNotFound());
    }

    @Test
    void getStatement_found_ok() throws Exception {
        UUID id = UUID.randomUUID();
        var stmt = sampleStatement(id);
        when(statementService.findById(eq(id), any())).thenReturn(Optional.of(stmt));
        mockMvc.perform(get("/api/v1/statements/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.customerId").value("CUST-001"));
    }

    @Test
    void getStatement_withCustomerIdParam_ok() throws Exception {
        UUID id = UUID.randomUUID();
        var stmt = sampleStatement(id);
        when(statementService.findById(eq(id), eq("CUST-001"))).thenReturn(Optional.of(stmt));
        mockMvc.perform(get("/api/v1/statements/" + id).param("customerId", "CUST-001"))
            .andExpect(status().isOk());
    }

    // -------------------------------------------------------
    // POST /api/v1/statements  (upload)
    // -------------------------------------------------------

    @Test
    void upload_validPdf_returns201() throws Exception {
        UUID id = UUID.randomUUID();
        var stmt = sampleStatement(id);
        when(statementService.upload(any(), anyString(), anyString(), any(), any(), any(), any()))
            .thenReturn(stmt);

        MockMultipartFile file = new MockMultipartFile(
            "file", "statement.pdf", "application/pdf", "pdf-bytes".getBytes());

        mockMvc.perform(multipart("/api/v1/statements")
                .file(file)
                .param("customerId", "CUST-001")
                .param("accountId", "ACC-001")
                .param("periodType", "MONTHLY")
                .param("periodStart", "2024-01-01T00:00:00")
                .param("periodEnd", "2024-01-31T23:59:00"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.customerId").value("CUST-001"));
    }

    @Test
    void upload_serviceThrowsBadRequest_400() throws Exception {
        when(statementService.upload(any(), anyString(), anyString(), any(), any(), any(), any()))
            .thenThrow(new ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST, "Only PDF files are accepted"));

        MockMultipartFile file = new MockMultipartFile(
            "file", "doc.docx", "application/octet-stream", "data".getBytes());

        mockMvc.perform(multipart("/api/v1/statements")
                .file(file)
                .param("customerId", "CUST-001")
                .param("accountId", "ACC-001")
                .param("periodType", "MONTHLY")
                .param("periodStart", "2024-01-01T00:00:00")
                .param("periodEnd", "2024-01-31T23:59:00"))
            .andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------
    // POST /api/v1/statements/{id}/download-link
    // -------------------------------------------------------

    @Test
    void createDownloadLink_validRequest_ok() throws Exception {
        UUID id = UUID.randomUUID();
        var resp = new DownloadLinkResponse(id, "http://localhost/api/v1/download/tok",
            LocalDateTime.now().plusHours(1), 1, "tok");
        when(statementService.createDownloadLink(eq(id), eq("CUST-001"), eq(60), eq(1), anyString()))
            .thenReturn(resp);

        var reqBody = new DownloadLinkRequest(60, 1);

        mockMvc.perform(post("/api/v1/statements/" + id + "/download-link")
                .param("customerId", "CUST-001")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reqBody)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").value("tok"))
            .andExpect(jsonPath("$.statementId").value(id.toString()));
    }

    @Test
    void createDownloadLink_statementNotFound_404() throws Exception {
        UUID id = UUID.randomUUID();
        when(statementService.createDownloadLink(any(), any(), anyInt(), anyInt(), anyString()))
            .thenThrow(new ResponseStatusException(NOT_FOUND, "Statement not found"));

        mockMvc.perform(post("/api/v1/statements/" + id + "/download-link")
                .param("customerId", "CUST-001")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new DownloadLinkRequest(60, 1))))
            .andExpect(status().isNotFound());
    }

    @Test
    void createDownloadLink_invalidBody_400() throws Exception {
        UUID id = UUID.randomUUID();
        // expiryMinutes=-1 violates @Min(1), maxDownloads=-1 violates @Min(1)
        mockMvc.perform(post("/api/v1/statements/" + id + "/download-link")
                .param("customerId", "CUST-001")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"expiryMinutes\":-1,\"maxDownloads\":-1}"))
            .andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------
    // DELETE /api/v1/statements/{id}
    // -------------------------------------------------------

    @Test
    void deleteStatement_found_returns204() throws Exception {
        UUID id = UUID.randomUUID();
        when(statementService.deleteStatement(eq(id), eq("CUST-001"))).thenReturn(true);

        mockMvc.perform(delete("/api/v1/statements/" + id).param("customerId", "CUST-001"))
            .andExpect(status().isNoContent());
    }

    @Test
    void deleteStatement_notFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(statementService.deleteStatement(eq(id), eq("CUST-001"))).thenReturn(false);

        mockMvc.perform(delete("/api/v1/statements/" + id).param("customerId", "CUST-001"))
            .andExpect(status().isNotFound());
    }

    // -------------------------------------------------------
    // helper
    // -------------------------------------------------------

    private StatementResponse sampleStatement(UUID id) {
        return new StatementResponse(id, "CUST-001", "ACC-001", "statement.pdf", 1024L,
            "application/pdf", "abc123", StatementPeriod.MONTHLY,
            LocalDateTime.of(2024, 1, 1, 0, 0), LocalDateTime.of(2024, 1, 31, 23, 59),
            StatementStatus.ACTIVE, "Jan statement", LocalDateTime.now(), LocalDateTime.now());
    }
}
