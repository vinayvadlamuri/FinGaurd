package com.fintech.fraud.config;

import com.fintech.fraud.service.RuleManagementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component @RequiredArgsConstructor @Slf4j
public class AppStartupRunner implements ApplicationRunner {
    private final RuleManagementService ruleManagementService;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Seeding default fraud rules...");
        ruleManagementService.seedDefaultRules();
        log.info("Fraud Rule Engine ready");
    }
}
