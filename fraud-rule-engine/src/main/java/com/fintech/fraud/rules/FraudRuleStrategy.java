package com.fintech.fraud.rules;

import com.fintech.fraud.dto.RuleResult;
import com.fintech.fraud.model.enums.RuleType;

public interface FraudRuleStrategy {
    RuleType getRuleType();
    String getRuleName();
    RuleResult evaluate(RuleContext context);
}
