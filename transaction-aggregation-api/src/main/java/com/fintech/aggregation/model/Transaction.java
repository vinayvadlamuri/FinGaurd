package com.fintech.aggregation.model;

import com.fintech.aggregation.model.enums.*;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "transactions",
    uniqueConstraints = @UniqueConstraint(name = "uq_external_source", columnNames = {"external_id","source"}),
    indexes = {
        @Index(name = "ix_txn_account", columnList = "account_id"),
        @Index(name = "ix_txn_date", columnList = "transaction_date"),
        @Index(name = "ix_txn_category", columnList = "category"),
        @Index(name = "ix_txn_source", columnList = "source")
    })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "external_id", nullable = false, length = 100)
    private String externalId;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private DataSource source;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Builder.Default @Column(length = 3)
    private String currency = "USD";

    @Enumerated(EnumType.STRING) @Column(name = "transaction_type", nullable = false, length = 10)
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING) @Builder.Default @Column(length = 20)
    private TransactionStatus status = TransactionStatus.COMPLETED;

    @Enumerated(EnumType.STRING) @Builder.Default @Column(length = 20)
    private TransactionCategory category = TransactionCategory.OTHER;

    @Column(name = "merchant_name", length = 255)
    private String merchantName;

    @Column(name = "merchant_category_code", length = 10)
    private String merchantCategoryCode;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "transaction_date", nullable = false)
    private LocalDateTime transactionDate;

    @CreationTimestamp @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
