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
public class CardNetworkCSource extends BaseDataSource {

    private static final List<String[]> MERCHANTS = List.of(
        new String[]{"Best Buy","5731"}, new String[]{"Home Depot","5200"},
        new String[]{"IKEA","5712"}, new String[]{"Costco","5300"},
        new String[]{"Target","5310"}, new String[]{"Nordstrom","5600"},
        new String[]{"Southwest Airlines","4511"}, new String[]{"Delta Air Lines","4511"},
        new String[]{"Hilton Hotels","7011"}, new String[]{"Planet Fitness","7941"},
        new String[]{"Mayo Clinic","8011"}, new String[]{"Walgreens","5912"}
    );

    private static final List<CustomerAccountInfo> CUSTOMERS = List.of(
        new CustomerAccountInfo("CUST-002","Bob Smith","bob@example.com","CNC-ACC-001","credit_card"),
        new CustomerAccountInfo("CUST-003","Carol Davis","carol@example.com","CNC-ACC-002","credit_card"),
        new CustomerAccountInfo("CUST-006","Frank Lee","frank@example.com","CNC-ACC-003","credit_card")
    );

    @Override public DataSource getSource() { return DataSource.CARD_NETWORK_C; }

    @Override
    public List<MockTransaction> fetchTransactions(int limit) {
        Random rng = new Random(456);
        List<MockTransaction> list = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, 250); i++) {
            CustomerAccountInfo c = CUSTOMERS.get(rng.nextInt(CUSTOMERS.size()));
            String[] m = MERCHANTS.get(rng.nextInt(MERCHANTS.size()));
            BigDecimal amount = BigDecimal.valueOf(10 + rng.nextDouble() * 1990).setScale(2, RoundingMode.HALF_UP);
            LocalDateTime date = LocalDateTime.now().minusDays(rng.nextInt(90)).minusHours(rng.nextInt(24));
            list.add(MockTransaction.builder()
                .externalId("CNC-" + (10000000 + rng.nextInt(90000000)))
                .accountNumber(c.accountNumber()).customerExternalId(c.customerExternalId())
                .customerName(c.customerName()).customerEmail(c.customerEmail())
                .amount(amount).currency("USD").transactionType(TransactionType.DEBIT)
                .merchantName(m[0]).merchantCategoryCode(m[1])
                .description("Card purchase - " + m[0]).transactionDate(date)
                .status(TransactionStatus.COMPLETED).accountType("credit_card")
                .source(DataSource.CARD_NETWORK_C).build());
        }
        return list;
    }

    @Override public List<CustomerAccountInfo> fetchAccounts() { return CUSTOMERS; }
}
