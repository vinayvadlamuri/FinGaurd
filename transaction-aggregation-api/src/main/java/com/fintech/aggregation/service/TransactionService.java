package com.fintech.aggregation.service;

import com.fintech.aggregation.dto.*;
import com.fintech.aggregation.model.*;
import com.fintech.aggregation.model.enums.*;
import com.fintech.aggregation.repository.*;
import com.fintech.aggregation.repository.specification.TransactionSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class TransactionService {
    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final CategorizationService categorizationService;

    @Transactional(readOnly = true)
    public PagedResponse<TransactionResponse> listTransactions(UUID accountId, TransactionCategory category,
            DataSource source, TransactionType type, LocalDateTime startDate, LocalDateTime endDate,
            BigDecimal minAmount, BigDecimal maxAmount, int page, int pageSize) {
        var spec = TransactionSpecification.withFilters(accountId, category, source, type, startDate, endDate, minAmount, maxAmount);
        Page<Transaction> result = transactionRepository.findAll(spec,
            PageRequest.of(page - 1, pageSize, Sort.by("transactionDate").descending()));
        return new PagedResponse<>(result.getTotalElements(), page, pageSize,
            result.getTotalPages(), result.getContent().stream().map(this::toResponse).toList());
    }

    @Transactional(readOnly = true)
    public Optional<TransactionResponse> findById(UUID id) {
        return transactionRepository.findById(id).map(this::toResponse);
    }

    @Transactional
    public boolean exists(String externalId, DataSource source) {
        return transactionRepository.existsByExternalIdAndSource(externalId, source);
    }

    @Transactional
    public Transaction createTransaction(Account account, String externalId, DataSource source,
            BigDecimal amount, String currency, TransactionType type, TransactionStatus status,
            String merchantName, String mcc, String description, LocalDateTime date) {
        TransactionCategory category = categorizationService.categorize(mcc, merchantName, description);
        return transactionRepository.save(Transaction.builder()
            .account(account).externalId(externalId).source(source).amount(amount).currency(currency)
            .transactionType(type).status(status).category(category).merchantName(merchantName)
            .merchantCategoryCode(mcc).description(description).transactionDate(date).build());
    }

    @Transactional
    public Customer getOrCreateCustomer(String externalId, String name, String email) {
        return customerRepository.findByExternalId(externalId).orElseGet(() ->
            customerRepository.save(Customer.builder().externalId(externalId).name(name).email(email).build()));
    }

    @Transactional
    public Account getOrCreateAccount(Customer customer, String accountNumber, String accountType, DataSource source) {
        return accountRepository.findByAccountNumber(accountNumber).orElseGet(() ->
            accountRepository.save(Account.builder().customer(customer)
                .accountNumber(accountNumber).accountType(accountType).source(source).build()));
    }

    private TransactionResponse toResponse(Transaction t) {
        return new TransactionResponse(t.getId(), t.getAccount().getId(), t.getExternalId(), t.getSource(),
            t.getAmount(), t.getCurrency(), t.getTransactionType(), t.getStatus(), t.getCategory(),
            t.getMerchantName(), t.getMerchantCategoryCode(), t.getDescription(),
            t.getTransactionDate(), t.getCreatedAt(), t.getUpdatedAt());
    }
}
