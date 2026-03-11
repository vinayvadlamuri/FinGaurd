package com.fintech.aggregation.service;

import com.fintech.aggregation.dto.SyncResult;
import com.fintech.aggregation.dto.SyncSummary;
import com.fintech.aggregation.model.Account;
import com.fintech.aggregation.model.Customer;
import com.fintech.aggregation.mocksource.BaseDataSource;
import com.fintech.aggregation.mocksource.MockTransaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;

@Service @RequiredArgsConstructor @Slf4j
public class SyncService {
    private final List<BaseDataSource> dataSources;
    private final TransactionService transactionService;

    public SyncSummary syncAll() {
        List<SyncResult> results = dataSources.stream().map(this::syncSource).toList();
        return new SyncSummary(results, results.stream().mapToInt(SyncResult::transactionsCreated).sum());
    }

    public SyncResult syncSource(BaseDataSource source) {
        log.info("Syncing from: {}", source.getSource());
        List<MockTransaction> txns = source.fetchTransactions(200);
        int created = 0, errors = 0;
        for (MockTransaction m : txns) {
            try {
                if (transactionService.exists(m.getExternalId(), m.getSource())) continue;
                Customer customer = transactionService.getOrCreateCustomer(m.getCustomerExternalId(), m.getCustomerName(), m.getCustomerEmail());
                Account account = transactionService.getOrCreateAccount(customer, m.getAccountNumber(), m.getAccountType(), m.getSource());
                transactionService.createTransaction(account, m.getExternalId(), m.getSource(), m.getAmount(),
                    m.getCurrency(), m.getTransactionType(), m.getStatus(), m.getMerchantName(),
                    m.getMerchantCategoryCode(), m.getDescription(), m.getTransactionDate());
                created++;
            } catch (Exception e) {
                log.error("Error processing {}: {}", m.getExternalId(), e.getMessage());
                errors++;
            }
        }
        log.info("Sync {}: {} created, {} errors", source.getSource(), created, errors);
        return new SyncResult(source.getSource().name(), txns.size(), created, errors);
    }
}
