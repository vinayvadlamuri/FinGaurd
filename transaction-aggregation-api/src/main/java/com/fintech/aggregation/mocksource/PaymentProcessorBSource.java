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
public class PaymentProcessorBSource extends BaseDataSource {

    private static final List<String[]> MERCHANTS = List.of(
        new String[]{"Uber","4121"}, new String[]{"Lyft","4121"},
        new String[]{"DoorDash","5812"}, new String[]{"Grubhub","5812"},
        new String[]{"Airbnb","7011"}, new String[]{"Booking.com","7011"},
        new String[]{"Spotify","7929"}, new String[]{"Apple iTunes","5735"},
        new String[]{"Google Play","5735"}, new String[]{"Etsy","5999"},
        new String[]{"eBay","5999"}, new String[]{"PayPal Transfer","6012"}
    );

    private static final List<CustomerAccountInfo> CUSTOMERS = List.of(
        new CustomerAccountInfo("CUST-001","Alice Johnson","alice@example.com","PPB-ACC-001","digital_wallet"),
        new CustomerAccountInfo("CUST-004","David Wilson","david@example.com","PPB-ACC-002","digital_wallet"),
        new CustomerAccountInfo("CUST-005","Eve Martinez","eve@example.com","PPB-ACC-003","digital_wallet")
    );

    @Override public DataSource getSource() { return DataSource.PAYMENT_PROCESSOR_B; }

    @Override
    public List<MockTransaction> fetchTransactions(int limit) {
        Random rng = new Random(123);
        List<MockTransaction> list = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, 150); i++) {
            CustomerAccountInfo c = CUSTOMERS.get(rng.nextInt(CUSTOMERS.size()));
            String[] m = MERCHANTS.get(rng.nextInt(MERCHANTS.size()));
            BigDecimal amount = BigDecimal.valueOf(1 + rng.nextDouble() * 199).setScale(2, RoundingMode.HALF_UP);
            LocalDateTime date = LocalDateTime.now().minusDays(rng.nextInt(90)).minusHours(rng.nextInt(24));
            list.add(MockTransaction.builder()
                .externalId("PPB-" + (1000000 + rng.nextInt(9000000)))
                .accountNumber(c.accountNumber()).customerExternalId(c.customerExternalId())
                .customerName(c.customerName()).customerEmail(c.customerEmail())
                .amount(amount).currency("USD").transactionType(TransactionType.DEBIT)
                .merchantName(m[0]).merchantCategoryCode(m[1])
                .description("Payment to " + m[0]).transactionDate(date)
                .status(TransactionStatus.COMPLETED).accountType("digital_wallet")
                .source(DataSource.PAYMENT_PROCESSOR_B).build());
        }
        return list;
    }

    @Override public List<CustomerAccountInfo> fetchAccounts() { return CUSTOMERS; }
}
