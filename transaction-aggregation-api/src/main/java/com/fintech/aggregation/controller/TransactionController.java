package com.fintech.aggregation.controller;

import com.fintech.aggregation.dto.PagedResponse;
import com.fintech.aggregation.dto.TransactionResponse;
import com.fintech.aggregation.model.enums.*;
import com.fintech.aggregation.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor @Tag(name = "Transactions")
public class TransactionController {
    private final TransactionService transactionService;

    @GetMapping
    @Operation(summary = "List transactions with filtering and pagination")
    public ResponseEntity<PagedResponse<TransactionResponse>> list(
            @RequestParam(required=false) UUID accountId,
            @RequestParam(required=false) TransactionCategory category,
            @RequestParam(required=false) DataSource source,
            @RequestParam(required=false) TransactionType transactionType,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required=false) BigDecimal minAmount,
            @RequestParam(required=false) BigDecimal maxAmount,
            @RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="50") int pageSize) {
        return ResponseEntity.ok(transactionService.listTransactions(accountId, category, source,
            transactionType, startDate, endDate, minAmount, maxAmount, page, Math.min(pageSize,500)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get transaction by ID")
    public ResponseEntity<TransactionResponse> getById(@PathVariable UUID id) {
        return transactionService.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
