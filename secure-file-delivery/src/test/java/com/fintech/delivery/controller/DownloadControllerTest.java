package com.fintech.delivery.controller;

import com.fintech.delivery.service.StatementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.http.HttpStatus.*;

@WebMvcTest(DownloadController.class)
class DownloadControllerTest {

    @Autowired MockMvc mockMvc;
    @MockBean  StatementService statementService;

    @Test
    void download_success_returnsPdfBytes() throws Exception {
        byte[] content = "PDF-CONTENT".getBytes();
        StatementService.FileDownload fd = new StatementService.FileDownload(content, "statement.pdf", "application/pdf");
        when(statementService.processDownload(eq("valid-token"), any())).thenReturn(fd);

        mockMvc.perform(get("/api/v1/download/valid-token"))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"statement.pdf\""))
            .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
            .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate"))
            .andExpect(header().string("Pragma", "no-cache"))
            .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, String.valueOf(content.length)))
            .andExpect(content().bytes(content));
    }

    @Test
    void download_invalidToken_returns401() throws Exception {
        when(statementService.processDownload(eq("bad-token"), any()))
            .thenThrow(new ResponseStatusException(UNAUTHORIZED, "Invalid or expired download token"));

        mockMvc.perform(get("/api/v1/download/bad-token"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void download_expiredToken_returns401() throws Exception {
        when(statementService.processDownload(eq("expired-token"), any()))
            .thenThrow(new ResponseStatusException(UNAUTHORIZED, "Download token has expired"));

        mockMvc.perform(get("/api/v1/download/expired-token"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void download_exhaustedToken_returns410() throws Exception {
        when(statementService.processDownload(eq("used-token"), any()))
            .thenThrow(new ResponseStatusException(GONE, "Download link has been exhausted"));

        mockMvc.perform(get("/api/v1/download/used-token"))
            .andExpect(status().isGone());
    }

    @Test
    void download_ioException_returns500() throws Exception {
        when(statementService.processDownload(eq("io-error-token"), any()))
            .thenThrow(new IOException("disk read error"));

        mockMvc.perform(get("/api/v1/download/io-error-token"))
            .andExpect(status().isInternalServerError());
    }
}

