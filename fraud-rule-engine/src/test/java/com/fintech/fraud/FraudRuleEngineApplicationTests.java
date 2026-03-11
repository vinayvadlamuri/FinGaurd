package com.fintech.fraud;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class FraudRuleEngineApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the full Spring context starts successfully with H2 and test config
    }

    @Test
    void mainMethod_delegatesToSpringApplicationRun() {
        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            mocked.when(() -> SpringApplication.run(FraudRuleEngineApplication.class, new String[]{}))
                  .thenReturn(mock(ConfigurableApplicationContext.class));

            FraudRuleEngineApplication.main(new String[]{});

            mocked.verify(() -> SpringApplication.run(FraudRuleEngineApplication.class, new String[]{}));
        }
    }
}
