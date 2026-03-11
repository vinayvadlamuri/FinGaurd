package com.fintech.aggregation.dto;
public record SyncResult(String source, int transactionsProcessed, int transactionsCreated, int errors) {}
