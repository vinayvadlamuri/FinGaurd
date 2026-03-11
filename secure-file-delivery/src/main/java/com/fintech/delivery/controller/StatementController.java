package com.fintech.delivery.controller;

import com.fintech.delivery.dto.*;
import com.fintech.delivery.model.enums.StatementPeriod;
import com.fintech.delivery.model.enums.StatementStatus;
import com.fintech.delivery.service.StatementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/statements")
@RequiredArgsConstructor @Tag(name = "Statements", description = "Statement upload and management")
public class StatementController {
    private final StatementService statementService;

    @PostMapping(consumes = "multipart/form-data")
    @Operation(summary = "Upload a PDF statement")
    public ResponseEntity<StatementResponse> upload(
            @RequestPart("file") MultipartFile file,
            @RequestParam String customerId,
            @RequestParam String accountId,
            @RequestParam StatementPeriod periodType,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime periodStart,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime periodEnd,
            @RequestParam(required = false) String description) {
        return ResponseEntity.status(201).body(
            statementService.upload(file, customerId, accountId, periodType, periodStart, periodEnd, description));
    }

    @GetMapping
    @Operation(summary = "List statements with optional filters")
    public ResponseEntity<PagedResponse<StatementResponse>> list(
            @RequestParam(required = false) String customerId,
            @RequestParam(required = false) String accountId,
            @RequestParam(required = false) StatementPeriod periodType,
            @RequestParam(required = false) StatementStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ResponseEntity.ok(statementService.listStatements(customerId, accountId, periodType, status, page, Math.min(pageSize, 100)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get statement by ID")
    public ResponseEntity<StatementResponse> getById(
            @PathVariable UUID id,
            @RequestParam(required = false) String customerId) {
        return statementService.findById(id, customerId)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/download-link")
    @Operation(summary = "Generate a secure, time-limited download link")
    public ResponseEntity<DownloadLinkResponse> createDownloadLink(
            @PathVariable UUID id,
            @RequestParam String customerId,
            @Valid @RequestBody DownloadLinkRequest req,
            HttpServletRequest request) {
        String baseUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
        return ResponseEntity.ok(statementService.createDownloadLink(id, customerId, req.expiryMinutes(), req.maxDownloads(), baseUrl));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete a statement")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @RequestParam String customerId) {
        return statementService.deleteStatement(id, customerId)
            ? ResponseEntity.noContent().build()
            : ResponseEntity.notFound().build();
    }
}
