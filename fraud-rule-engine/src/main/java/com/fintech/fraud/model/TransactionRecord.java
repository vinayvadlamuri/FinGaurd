package com.fintech.fraud.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "transaction_records",
    indexes = {
        @Index(name = "ix_txn_rec_customer", columnList = "customer_id"),
        @Index(name = "ix_txn_rec_account", columnList = "account_id"),
        @Index(name = "ix_txn_rec_date", columnList = "transaction_date")
    })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TransactionRecord {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "transaction_id", nullable = false, unique = true, length = 100)
    private String transactionId;

    @Column(name = "customer_id", nullable = false, length = 100)
    private String customerId;

    @Column(name = "account_id", nullable = false, length = 100)
    private String accountId;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Builder.Default @Column(length = 3)
    private String currency = "USD";

    @Column(name = "merchant_name", length = 255)
    private String merchantName;

    @Column(name = "merchant_category", length = 100)
    private String merchantCategory;

    @Column(length = 100)
    private String category;

    @Column(name = "country_code", length = 10)
    private String countryCode;

    @Column(name = "transaction_date", nullable = false)
    private LocalDateTime transactionDate;

    @CreationTimestamp @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
