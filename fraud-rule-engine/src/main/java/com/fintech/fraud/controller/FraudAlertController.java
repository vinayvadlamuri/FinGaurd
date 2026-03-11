package com.fintech.fraud.controller;

import com.fintech.fraud.dto.*;
import com.fintech.fraud.model.enums.AlertStatus;
import com.fintech.fraud.model.enums.FraudSeverity;
import com.fintech.fraud.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/fraud/alerts")
@RequiredArgsConstructor @Tag(name = "Fraud Alerts")
public class FraudAlertController {
    private final AlertService alertService;

    @GetMapping
    @Operation(summary = "List fraud alerts with optional filters")
    public Page<FraudAlertResponse> list(
            @RequestParam(required=false) AlertStatus status,
            @RequestParam(required=false) FraudSeverity severity,
            @RequestParam(required=false) String customerId,
            @RequestParam(required=false) String accountId,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="50") int pageSize) {
        return alertService.listAlerts(status, severity, customerId, accountId, startDate, endDate, page, Math.min(pageSize,200));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get fraud statistics")
    public FraudStatsResponse stats() { return alertService.getStats(); }

    @GetMapping("/{id}")
    @Operation(summary = "Get a fraud alert by ID")
    public ResponseEntity<FraudAlertResponse> getById(@PathVariable UUID id) {
        return alertService.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/review")
    @Operation(summary = "Review and update a fraud alert status")
    public ResponseEntity<FraudAlertResponse> review(@PathVariable UUID id, @Valid @RequestBody AlertReviewRequest req) {
        return alertService.reviewAlert(id, req).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
