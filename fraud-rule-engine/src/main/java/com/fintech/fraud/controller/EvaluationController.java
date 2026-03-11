package com.fintech.fraud.controller;

import com.fintech.fraud.dto.EvaluationResult;
import com.fintech.fraud.dto.TransactionInput;
import com.fintech.fraud.service.RuleEngineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor @Tag(name = "Evaluation", description = "Transaction fraud evaluation")
public class EvaluationController {
    private final RuleEngineService ruleEngineService;

    @PostMapping("/evaluate")
    @Operation(summary = "Evaluate a transaction against all active fraud rules")
    public ResponseEntity<EvaluationResult> evaluate(@Valid @RequestBody TransactionInput input) {
        return ResponseEntity.ok(ruleEngineService.evaluate(input));
    }
}
