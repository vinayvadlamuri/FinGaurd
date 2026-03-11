package com.fintech.aggregation.dto;
import java.util.List;
public record SyncSummary(List<SyncResult> results, int totalCreated) {}
