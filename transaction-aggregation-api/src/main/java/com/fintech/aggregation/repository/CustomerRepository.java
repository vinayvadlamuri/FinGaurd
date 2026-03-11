package com.fintech.aggregation.repository;

import com.fintech.aggregation.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {
    Optional<Customer> findByExternalId(String externalId);
}
