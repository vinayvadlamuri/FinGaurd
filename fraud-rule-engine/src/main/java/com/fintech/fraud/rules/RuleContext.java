package com.fintech.fraud.rules;

import com.fintech.fraud.dto.TransactionInput;
import lombok.Builder;
import lombok.Getter;
import java.util.List;

@Getter @Builder
public class RuleContext {
    private final TransactionInput transaction;
    private final List<TransactionInput> recentTransactions;
}
