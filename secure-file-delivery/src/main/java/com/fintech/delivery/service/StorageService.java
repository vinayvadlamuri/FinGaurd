package com.fintech.delivery.service;

import com.fintech.delivery.config.DeliveryProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class StorageService {
    private final DeliveryProperties props;

    public record StoredFile(String storedFilename, String filePath, long fileSize, String checksum) {}

    public StoredFile store(MultipartFile file, String customerId) throws IOException {
        String safeCustomerId = customerId.replaceAll("[^a-zA-Z0-9\\-_]", "");
        Path customerDir = Paths.get(props.getStorage().getPath(), safeCustomerId);
        Files.createDirectories(customerDir);

        String ext = getExtension(file.getOriginalFilename());
        String storedFilename = UUID.randomUUID() + ext;
        Path filePath = customerDir.resolve(storedFilename);

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (DigestInputStream dis = new DigestInputStream(file.getInputStream(), digest)) {
                Files.copy(dis, filePath, StandardCopyOption.REPLACE_EXISTING);
            }
            String checksum = HexFormat.of().formatHex(digest.digest());
            long fileSize = Files.size(filePath);
            log.info("Stored file {} ({} bytes) for customer {}", storedFilename, fileSize, customerId);
            return new StoredFile(storedFilename, filePath.toString(), fileSize, checksum);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    public byte[] readFile(String filePath) throws IOException {
        return Files.readAllBytes(Paths.get(filePath));
    }

    public void deleteFile(String filePath) {
        try {
            Files.deleteIfExists(Paths.get(filePath));
        } catch (IOException e) {
            log.warn("Could not delete file {}: {}", filePath, e.getMessage());
        }
    }

    public boolean exists(String filePath) {
        return Files.exists(Paths.get(filePath));
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return ".pdf";
        return filename.substring(filename.lastIndexOf('.'));
    }
}
