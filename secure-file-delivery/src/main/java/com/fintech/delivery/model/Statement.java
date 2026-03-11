package com.fintech.delivery.model;

import com.fintech.delivery.model.enums.StatementPeriod;
import com.fintech.delivery.model.enums.StatementStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "statements", indexes = {
    @Index(name = "ix_stmt_customer", columnList = "customer_id"),
    @Index(name = "ix_stmt_account", columnList = "account_id"),
    @Index(name = "ix_stmt_period", columnList = "period_start")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Statement {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "customer_id", nullable = false, length = 100)
    private String customerId;

    @Column(name = "account_id", nullable = false, length = 100)
    private String accountId;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "stored_filename", nullable = false, length = 255)
    private String storedFilename;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Builder.Default
    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType = "application/pdf";

    @Column(nullable = false, length = 64)
    private String checksum;

    @Enumerated(EnumType.STRING)
    @Column(name = "period_type", nullable = false, length = 20)
    private StatementPeriod periodType;

    @Column(name = "period_start", nullable = false)
    private LocalDateTime periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDateTime periodEnd;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false, length = 20)
    private StatementStatus status = StatementStatus.ACTIVE;

    @Column(columnDefinition = "TEXT")
    private String description;

    @CreationTimestamp @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
