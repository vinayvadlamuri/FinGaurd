package com.fintech.aggregation.controller;

import com.fintech.aggregation.dto.*;
import com.fintech.aggregation.model.Account;
import com.fintech.aggregation.model.Customer;
import com.fintech.aggregation.repository.AccountRepository;
import com.fintech.aggregation.repository.CustomerRepository;
import com.fintech.aggregation.service.AggregationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor @Tag(name = "Accounts")
public class AccountController {
    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final AggregationService aggregationService;

    @GetMapping
    @Operation(summary = "List all accounts")
    public List<AccountResponse> list() {
        return accountRepository.findAll().stream().map(this::toDto).toList();
    }

    @GetMapping("/customers")
    @Operation(summary = "List all customers")
    public List<CustomerResponse> listCustomers() {
        return customerRepository.findAll().stream().map(this::toCustomerDto).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get account by ID")
    public ResponseEntity<AccountResponse> get(@PathVariable UUID id) {
        return accountRepository.findById(id).map(a -> ResponseEntity.ok(toDto(a))).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/summary")
    @Operation(summary = "Spending summary for an account")
    public ResponseEntity<SpendingSummary> summary(@PathVariable UUID id) {
        if (!accountRepository.existsById(id)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(aggregationService.getSpendingSummary(id));
    }

    private AccountResponse toDto(Account a) {
        return new AccountResponse(a.getId(), a.getCustomer().getId(), a.getAccountNumber(),
            a.getAccountType(), a.getCurrency(), a.getBalance(), a.getSource(), a.getCreatedAt());
    }
    private CustomerResponse toCustomerDto(Customer c) {
        return new CustomerResponse(c.getId(), c.getExternalId(), c.getName(), c.getEmail(), c.getCreatedAt());
    }
}
