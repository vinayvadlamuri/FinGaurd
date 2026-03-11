package com.fintech.aggregation.dto;
import java.time.LocalDateTime; import java.util.UUID;
public record CustomerResponse(UUID id, String externalId, String name, String email, LocalDateTime createdAt) {}
