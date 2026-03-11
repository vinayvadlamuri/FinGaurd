package com.fintech.delivery.config;

import org.junit.jupiter.api.*;
import org.springframework.boot.ApplicationArguments;

import java.io.IOException;
import java.nio.file.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;

class AppStartupRunnerTest {

    private Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        tempDir = Files.createTempDirectory("startup-test-");
    }

    @AfterEach
    void tearDown() throws IOException {
        if (Files.exists(tempDir)) {
            Files.walk(tempDir)
                .sorted(java.util.Comparator.reverseOrder())
                .forEach(p -> { try { Files.deleteIfExists(p); } catch (IOException ignored) {} });
        }
    }

    @Test
    void run_createsStorageDirectoryIfMissing() throws Exception {
        Path newDir = tempDir.resolve("storage/new-sub");
        DeliveryProperties props = new DeliveryProperties();
        props.getStorage().setPath(newDir.toString());

        AppStartupRunner runner = new AppStartupRunner(props);
        runner.run(mock(ApplicationArguments.class));

        assertThat(Files.exists(newDir)).isTrue();
        assertThat(Files.isDirectory(newDir)).isTrue();
    }

    @Test
    void run_existingDirectory_doesNotThrow() throws Exception {
        // tempDir already exists
        DeliveryProperties props = new DeliveryProperties();
        props.getStorage().setPath(tempDir.toString());

        AppStartupRunner runner = new AppStartupRunner(props);
        assertThatCode(() -> runner.run(mock(ApplicationArguments.class)))
            .doesNotThrowAnyException();
    }
}

