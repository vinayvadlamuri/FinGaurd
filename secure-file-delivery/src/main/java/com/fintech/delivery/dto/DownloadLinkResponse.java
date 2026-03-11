package com.fintech.delivery.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record DownloadLinkResponse(
    UUID statementId,
    String downloadUrl,
    LocalDateTime expiresAt,
    int maxDownloads,
    String token
) {}
