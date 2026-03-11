package com.fintech.aggregation.controller;

import com.fintech.aggregation.dto.PagedResponse;
import com.fintech.aggregation.dto.TransactionResponse;
import com.fintech.aggregation.model.enums.*;
import com.fintech.aggregation.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {
    @Autowired MockMvc mockMvc;
    @MockBean TransactionService transactionService;

    @Test
    void listTransactions_ok() throws Exception {
        when(transactionService.listTransactions(any(),any(),any(),any(),any(),any(),any(),any(),anyInt(),anyInt()))
            .thenReturn(new PagedResponse<>(0L, 1, 50, 0, List.of()));
        mockMvc.perform(get("/api/v1/transactions"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(0))
            .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    void getTransaction_notFound() throws Exception {
        when(transactionService.findById(any())).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/v1/transactions/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void getTransaction_found() throws Exception {
        UUID id = UUID.randomUUID();
        var txn = new TransactionResponse(id, UUID.randomUUID(), "EXT-001", DataSource.BANK_A,
            BigDecimal.valueOf(100), "USD", TransactionType.DEBIT, TransactionStatus.COMPLETED,
            TransactionCategory.DINING, "Starbucks", "5812", "Coffee", LocalDateTime.now(), LocalDateTime.now(), LocalDateTime.now());
        when(transactionService.findById(id)).thenReturn(Optional.of(txn));
        mockMvc.perform(get("/api/v1/transactions/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.category").value("DINING"));
    }
}
