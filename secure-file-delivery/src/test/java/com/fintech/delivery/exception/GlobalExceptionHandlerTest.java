package com.fintech.delivery.exception;

import com.fintech.delivery.service.StatementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import com.fintech.delivery.controller.StatementController;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StatementController.class)
class GlobalExceptionHandlerTest {

    @Autowired MockMvc mockMvc;
    @MockBean  StatementService statementService;

    @Test
    void handleResponseStatusException_returns_problemDetail() throws Exception {
        when(statementService.findById(any(), any()))
            .thenThrow(new ResponseStatusException(NOT_FOUND, "Statement not found"));

        mockMvc.perform(get("/api/v1/statements/" + UUID.randomUUID()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Statement not found"));
    }

    @Test
    void handleValidationException_returns400WithErrors() throws Exception {
        // POST download-link with invalid JSON body triggers MethodArgumentNotValidException
        mockMvc.perform(post("/api/v1/statements/" + UUID.randomUUID() + "/download-link")
                .param("customerId", "C1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"expiryMinutes\":-1,\"maxDownloads\":-1}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors").exists());
    }

    @Test
    void handleGenericException_returns500() throws Exception {
        when(statementService.findById(any(), any()))
            .thenThrow(new RuntimeException("Unexpected DB failure"));

        mockMvc.perform(get("/api/v1/statements/" + UUID.randomUUID()))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.detail").value("An unexpected error occurred"));
    }
}

