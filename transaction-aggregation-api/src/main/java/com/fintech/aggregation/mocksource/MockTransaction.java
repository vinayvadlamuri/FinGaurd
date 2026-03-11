package com.fintech.aggregation.mocksource;

import com.fintech.aggregation.model.enums.DataSource;
import com.fintech.aggregation.model.enums.TransactionStatus;
import com.fintech.aggregation.model.enums.TransactionType;
import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter @Builder
public class MockTransaction {
    private String externalId;
    private String accountNumber;
    private String customerExternalId;
    private String customerName;
    private String customerEmail;
    private BigDecimal amount;
    private String currency;
    private TransactionType transactionType;
    private String merchantName;
    private String merchantCategoryCode;
    private String description;
    private LocalDateTime transactionDate;
    private TransactionStatus status;
    private String accountType;
    private DataSource source;
}
