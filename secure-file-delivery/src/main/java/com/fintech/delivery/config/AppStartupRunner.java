package com.fintech.delivery.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.file.*;

@Component @RequiredArgsConstructor @Slf4j
public class AppStartupRunner implements ApplicationRunner {
    private final DeliveryProperties props;

    @Override
    public void run(ApplicationArguments args) throws IOException {
        Path storagePath = Paths.get(props.getStorage().getPath());
        Files.createDirectories(storagePath);
        log.info("Storage directory ready: {}", storagePath.toAbsolutePath());
        log.info("Secure File Delivery Service ready");
    }
}
