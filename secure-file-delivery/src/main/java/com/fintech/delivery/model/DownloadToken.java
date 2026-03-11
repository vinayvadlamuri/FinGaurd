package com.fintech.delivery.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "download_tokens", indexes = {
    @Index(name = "ix_token_hash", columnList = "token_hash"),
    @Index(name = "ix_token_statement", columnList = "statement_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DownloadToken {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "statement_id", nullable = false)
    private Statement statement;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "customer_id", nullable = false, length = 100)
    private String customerId;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Builder.Default @Column(name = "is_used")
    private boolean isUsed = false;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @Builder.Default @Column(name = "download_count")
    private int downloadCount = 0;

    @Builder.Default @Column(name = "max_downloads")
    private int maxDownloads = 1;

    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    @CreationTimestamp @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
