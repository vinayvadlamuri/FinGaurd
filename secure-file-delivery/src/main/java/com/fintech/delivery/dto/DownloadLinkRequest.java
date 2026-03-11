package com.fintech.delivery.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record DownloadLinkRequest(
    @Min(1) @Max(1440) int expiryMinutes,
    @Min(1) @Max(10) int maxDownloads
) {
    public DownloadLinkRequest {
        if (expiryMinutes == 0) expiryMinutes = 60;
        if (maxDownloads == 0) maxDownloads = 1;
    }
}
