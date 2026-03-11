package com.fintech.fraud.controller;

import com.fintech.fraud.dto.FraudRuleCreateRequest;
import com.fintech.fraud.dto.FraudRuleResponse;
import com.fintech.fraud.service.RuleManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/fraud/rules")
@RequiredArgsConstructor @Tag(name = "Fraud Rules")
public class FraudRuleController {
    private final RuleManagementService ruleManagementService;

    @GetMapping
    @Operation(summary = "List all fraud rules")
    public List<FraudRuleResponse> list() { return ruleManagementService.listRules(); }

    @GetMapping("/{id}")
    @Operation(summary = "Get fraud rule by ID")
    public ResponseEntity<FraudRuleResponse> getById(@PathVariable UUID id) {
        return ruleManagementService.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Create a custom fraud rule")
    public ResponseEntity<FraudRuleResponse> create(@Valid @RequestBody FraudRuleCreateRequest req) {
        return ResponseEntity.status(201).body(ruleManagementService.createRule(req));
    }

    @PatchMapping("/{id}/enable")
    @Operation(summary = "Enable a fraud rule")
    public ResponseEntity<FraudRuleResponse> enable(@PathVariable UUID id) {
        return ruleManagementService.toggleRule(id, true).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/disable")
    @Operation(summary = "Disable a fraud rule")
    public ResponseEntity<FraudRuleResponse> disable(@PathVariable UUID id) {
        return ruleManagementService.toggleRule(id, false).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
