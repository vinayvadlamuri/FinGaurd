package com.fintech.fraud.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "fraud.rules")
@Getter @Setter
public class FraudRulesProperties {
    private double highAmountThreshold = 10000.0;
    private int velocityWindowMinutes = 60;
    private int velocityMaxTransactions = 10;
    private double roundNumberThreshold = 500.0;
    private int offHoursStart = 0;
    private int offHoursEnd = 5;
    private double offHoursAmountThreshold = 1000.0;
    private int duplicateWindowMinutes = 5;
    private double scoreFlagThreshold = 50.0;
}
