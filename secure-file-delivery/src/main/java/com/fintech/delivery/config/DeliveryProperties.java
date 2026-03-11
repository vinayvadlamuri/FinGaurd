package com.fintech.delivery.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "delivery")
@Getter @Setter
public class DeliveryProperties {
    private Storage storage = new Storage();
    private Token token = new Token();

    @Getter @Setter
    public static class Storage {
        private String path = "./storage";
    }

    @Getter @Setter
    public static class Token {
        private String secret = "change-me-in-production-use-32-chars-minimum";
        private int defaultExpiryMinutes = 60;
        private int maxExpiryMinutes = 1440;
    }
}
