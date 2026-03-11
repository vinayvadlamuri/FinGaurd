package com.fintech.fraud.model;

import com.fintech.fraud.model.enums.AlertStatus;
import com.fintech.fraud.model.enums.FraudSeverity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "fraud_alerts",
    indexes = {
        @Index(name = "ix_alert_status", columnList = "status"),
        @Index(name = "ix_alert_severity", columnList = "severity"),
        @Index(name = "ix_alert_customer", columnList = "customer_id"),
        @Index(name = "ix_alert_created", columnList = "created_at")
    })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FraudAlert {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_record_id", nullable = false)
    private TransactionRecord transactionRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fraud_rule_id", nullable = false)
    private FraudRule fraudRule;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private FraudSeverity severity;

    @Enumerated(EnumType.STRING) @Builder.Default @Column(nullable = false, length = 20)
    private AlertStatus status = AlertStatus.OPEN;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal score;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(columnDefinition = "TEXT")
    private String evidence;

    @Column(name = "customer_id", nullable = false, length = 100)
    private String customerId;

    @Column(name = "account_id", nullable = false, length = 100)
    private String accountId;

    @Column(name = "reviewer_notes", columnDefinition = "TEXT")
    private String reviewerNotes;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @CreationTimestamp @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
