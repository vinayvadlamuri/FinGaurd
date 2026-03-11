package com.fintech.aggregation.controller;

import com.fintech.aggregation.dto.*;
import com.fintech.aggregation.service.AggregationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor @Tag(name = "Analytics")
public class AnalyticsController {
    private final AggregationService aggregationService;

    @GetMapping("/spending-summary")
    @Operation(summary = "Spending summary with category breakdown")
    public SpendingSummary spendingSummary(@RequestParam(required=false) UUID accountId) {
        return aggregationService.getSpendingSummary(accountId);
    }

    @GetMapping("/monthly-trends")
    @Operation(summary = "Monthly spending and income trends")
    public List<MonthlyTrend> monthlyTrends(@RequestParam(required=false) UUID accountId) {
        return aggregationService.getMonthlyTrends(accountId);
    }

    @GetMapping("/top-merchants")
    @Operation(summary = "Top merchants by spending")
    public List<MerchantSummary> topMerchants(@RequestParam(required=false) UUID accountId,
            @RequestParam(defaultValue="10") int limit) {
        return aggregationService.getTopMerchants(accountId, Math.min(limit, 50));
    }
}
