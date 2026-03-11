package com.fintech.aggregation.mocksource;

import com.fintech.aggregation.model.enums.DataSource;
import com.fintech.aggregation.model.enums.TransactionStatus;
import com.fintech.aggregation.model.enums.TransactionType;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Component
public class BankASource extends BaseDataSource {

    private static final List<String[]> MERCHANTS = List.of(
        new String[]{"Walmart Supercenter","5411"}, new String[]{"Kroger","5411"},
        new String[]{"Whole Foods Market","5411"}, new String[]{"McDonald's","5812"},
        new String[]{"Starbucks","5812"}, new String[]{"Shell Gas Station","5541"},
        new String[]{"AT&T Wireless","4813"}, new String[]{"Netflix","7841"},
        new String[]{"Amazon.com","5999"}, new String[]{"CVS Pharmacy","5912"},
        new String[]{"Electric Company","4911"}, new String[]{"Water Utility","4941"}
    );

    private static final List<CustomerAccountInfo> CUSTOMERS = List.of(
        new CustomerAccountInfo("CUST-001","Alice Johnson","alice@example.com","BANK-A-ACC-001","checking"),
        new CustomerAccountInfo("CUST-002","Bob Smith","bob@example.com","BANK-A-ACC-002","checking"),
        new CustomerAccountInfo("CUST-003","Carol Davis","carol@example.com","BANK-A-ACC-003","checking")
    );

    @Override public DataSource getSource() { return DataSource.BANK_A; }

    @Override
    public List<MockTransaction> fetchTransactions(int limit) {
        Random rng = new Random(42);
        List<MockTransaction> list = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, 200); i++) {
            CustomerAccountInfo c = CUSTOMERS.get(rng.nextInt(CUSTOMERS.size()));
            String[] m = MERCHANTS.get(rng.nextInt(MERCHANTS.size()));
            boolean isDebit = rng.nextDouble() > 0.1;
            BigDecimal amount = BigDecimal.valueOf(5 + rng.nextDouble() * 495).setScale(2, RoundingMode.HALF_UP);
            LocalDateTime date = LocalDateTime.now().minusDays(rng.nextInt(90)).minusHours(rng.nextInt(24));
            list.add(MockTransaction.builder()
                .externalId("BANK-A-" + (100000 + rng.nextInt(900000)))
                .accountNumber(c.accountNumber()).customerExternalId(c.customerExternalId())
                .customerName(c.customerName()).customerEmail(c.customerEmail())
                .amount(amount).currency("USD")
                .transactionType(isDebit ? TransactionType.DEBIT : TransactionType.CREDIT)
                .merchantName(isDebit ? m[0] : "Direct Deposit")
                .merchantCategoryCode(isDebit ? m[1] : "6012")
                .description(isDebit ? "Purchase at " + m[0] : "Payroll deposit")
                .transactionDate(date).status(TransactionStatus.COMPLETED)
                .accountType("checking").source(DataSource.BANK_A).build());
        }
        return list;
    }

    @Override public List<CustomerAccountInfo> fetchAccounts() { return CUSTOMERS; }
}
