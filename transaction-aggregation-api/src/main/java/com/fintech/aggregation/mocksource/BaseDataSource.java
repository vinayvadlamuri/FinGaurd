package com.fintech.aggregation.mocksource;

import com.fintech.aggregation.model.enums.DataSource;
import java.util.List;

public abstract class BaseDataSource {
    public abstract DataSource getSource();
    public abstract List<MockTransaction> fetchTransactions(int limit);

    public record CustomerAccountInfo(String customerExternalId, String customerName,
        String customerEmail, String accountNumber, String accountType) {}

    public abstract List<CustomerAccountInfo> fetchAccounts();
}
