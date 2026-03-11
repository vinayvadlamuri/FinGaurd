package com.fintech.delivery.service;

import com.fintech.delivery.config.DeliveryProperties;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockMultipartFile;
import java.io.IOException;
import java.nio.file.*;
import static org.assertj.core.api.Assertions.*;

class StorageServiceTest {

    private StorageService storageService;
    private Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        tempDir = Files.createTempDirectory("storage-test-");
        DeliveryProperties props = new DeliveryProperties();
        props.getStorage().setPath(tempDir.toString());
        storageService = new StorageService(props);
    }

    @AfterEach
    void tearDown() throws IOException {
        // cleanup temp dir
        if (Files.exists(tempDir)) {
            Files.walk(tempDir)
                .sorted(java.util.Comparator.reverseOrder())
                .forEach(p -> { try { Files.deleteIfExists(p); } catch (IOException ignored) {} });
        }
    }

    // --- store() ---

    @Test
    void store_pdfFile_returnsStoredFile() throws IOException {
        byte[] content = "fake pdf content".getBytes();
        MockMultipartFile file = new MockMultipartFile(
            "file", "statement.pdf", "application/pdf", content);

        StorageService.StoredFile stored = storageService.store(file, "CUST-001");

        assertThat(stored.storedFilename()).endsWith(".pdf");
        assertThat(stored.fileSize()).isEqualTo(content.length);
        assertThat(stored.checksum()).hasSize(64);
        assertThat(stored.filePath()).contains("CUST-001");
        assertThat(Files.exists(Paths.get(stored.filePath()))).isTrue();
    }

    @Test
    void store_fileWithNoExtension_usesPdfDefault() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "statement", "application/pdf", "data".getBytes());

        StorageService.StoredFile stored = storageService.store(file, "CUST-002");

        assertThat(stored.storedFilename()).endsWith(".pdf");
    }

    @Test
    void store_nullOriginalFilename_usesPdfDefault() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", null, "application/pdf", "data".getBytes());

        StorageService.StoredFile stored = storageService.store(file, "CUST-003");

        assertThat(stored.storedFilename()).endsWith(".pdf");
    }

    @Test
    void store_sanitizesCustomerId() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
            "file", "test.pdf", "application/pdf", "data".getBytes());

        // customer ID with special chars
        StorageService.StoredFile stored = storageService.store(file, "CUST/../evil");

        assertThat(stored.filePath()).doesNotContain("..");
    }

    @Test
    void store_createsChecksumCorrectly() throws IOException {
        byte[] content = "deterministic content".getBytes();
        MockMultipartFile file1 = new MockMultipartFile("f", "a.pdf", "application/pdf", content);
        MockMultipartFile file2 = new MockMultipartFile("f", "b.pdf", "application/pdf", content);

        StorageService.StoredFile s1 = storageService.store(file1, "C1");
        StorageService.StoredFile s2 = storageService.store(file2, "C2");

        assertThat(s1.checksum()).isEqualTo(s2.checksum());
    }

    // --- readFile() ---

    @Test
    void readFile_existingFile_returnsBytes() throws IOException {
        byte[] expected = "hello world".getBytes();
        Path file = tempDir.resolve("test.txt");
        Files.write(file, expected);

        byte[] actual = storageService.readFile(file.toString());

        assertThat(actual).isEqualTo(expected);
    }

    // --- deleteFile() ---

    @Test
    void deleteFile_existingFile_deletesIt() throws IOException {
        Path file = tempDir.resolve("to-delete.txt");
        Files.write(file, "delete me".getBytes());
        assertThat(Files.exists(file)).isTrue();

        storageService.deleteFile(file.toString());

        assertThat(Files.exists(file)).isFalse();
    }

    @Test
    void deleteFile_nonExistingFile_doesNotThrow() {
        assertThatCode(() -> storageService.deleteFile(tempDir + "/nonexistent.pdf"))
            .doesNotThrowAnyException();
    }

    // --- exists() ---

    @Test
    void exists_existingFile_returnsTrue() throws IOException {
        Path file = tempDir.resolve("exists.txt");
        Files.write(file, "data".getBytes());

        assertThat(storageService.exists(file.toString())).isTrue();
    }

    @Test
    void exists_nonExistingFile_returnsFalse() {
        assertThat(storageService.exists(tempDir + "/missing.pdf")).isFalse();
    }
}

