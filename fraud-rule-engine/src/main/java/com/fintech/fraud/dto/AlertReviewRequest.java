package com.fintech.fraud.dto;

import com.fintech.fraud.model.enums.AlertStatus;
import jakarta.validation.constraints.NotNull;

public record AlertReviewRequest(@NotNull AlertStatus status, String reviewerNotes) {}
