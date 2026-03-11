package com.fintech.aggregation.integration;

import com.fintech.aggregation.repository.TransactionRepository;
import com.fintech.aggregation.service.SyncService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest @ActiveProfiles("test")
class SyncIntegrationTest {
    @Autowired SyncService syncService;
    @Autowired TransactionRepository transactionRepository;

    @Test
    void syncAll_createsTransactions() {
        var result = syncService.syncAll();
        assertThat(result.totalCreated()).isGreaterThan(0);
        assertThat(result.results()).hasSize(3);
        assertThat(transactionRepository.count()).isGreaterThan(0);
    }

    @Test
    void syncAll_isIdempotent() {
        syncService.syncAll();
        long first = transactionRepository.count();
        syncService.syncAll();
        assertThat(transactionRepository.count()).isEqualTo(first);
    }
}
