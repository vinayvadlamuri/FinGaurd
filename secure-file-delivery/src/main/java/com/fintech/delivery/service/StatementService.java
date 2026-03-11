package com.fintech.delivery.service;

import com.fintech.delivery.config.DeliveryProperties;
import com.fintech.delivery.dto.*;
import com.fintech.delivery.model.DownloadToken;
import com.fintech.delivery.model.Statement;
import com.fintech.delivery.model.enums.StatementPeriod;
import com.fintech.delivery.model.enums.StatementStatus;
import com.fintech.delivery.repository.DownloadTokenRepository;
import com.fintech.delivery.repository.StatementRepository;
import io.jsonwebtoken.Claims;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class StatementService {
    private final StatementRepository statementRepository;
    private final DownloadTokenRepository downloadTokenRepository;
    private final StorageService storageService;
    private final TokenService tokenService;
    private final DeliveryProperties props;

    private static final List<String> ALLOWED_CONTENT_TYPES = List.of("application/pdf");

    @Transactional
    public StatementResponse upload(MultipartFile file, String customerId, String accountId,
            StatementPeriod periodType, LocalDateTime periodStart, LocalDateTime periodEnd, String description) {
        if (!ALLOWED_CONTENT_TYPES.contains(file.getContentType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only PDF files are accepted. Got: " + file.getContentType());
        }
        try {
            StorageService.StoredFile stored = storageService.store(file, customerId);
            Statement statement = Statement.builder()
                .customerId(customerId).accountId(accountId)
                .originalFilename(file.getOriginalFilename() != null ? file.getOriginalFilename() : "statement.pdf")
                .storedFilename(stored.storedFilename()).filePath(stored.filePath())
                .fileSize(stored.fileSize()).contentType(file.getContentType())
                .checksum(stored.checksum()).periodType(periodType)
                .periodStart(periodStart).periodEnd(periodEnd).description(description)
                .build();
            return toResponse(statementRepository.save(statement));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public PagedResponse<StatementResponse> listStatements(String customerId, String accountId,
            StatementPeriod periodType, StatementStatus status, int page, int pageSize) {
        Specification<Statement> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.notEqual(root.get("status"), StatementStatus.DELETED));
            if (customerId != null) predicates.add(cb.equal(root.get("customerId"), customerId));
            if (accountId != null) predicates.add(cb.equal(root.get("accountId"), accountId));
            if (periodType != null) predicates.add(cb.equal(root.get("periodType"), periodType));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Statement> result = statementRepository.findAll(spec,
            PageRequest.of(page - 1, pageSize, Sort.by("createdAt").descending()));
        return new PagedResponse<>(result.getTotalElements(), page, pageSize, result.getTotalPages(),
            result.getContent().stream().map(this::toResponse).toList());
    }

    @Transactional(readOnly = true)
    public Optional<StatementResponse> findById(UUID id, String customerId) {
        Optional<Statement> stmt = customerId != null
            ? statementRepository.findByIdAndCustomerIdAndStatusNot(id, customerId, StatementStatus.DELETED)
            : statementRepository.findByIdAndStatusNot(id, StatementStatus.DELETED);
        return stmt.map(this::toResponse);
    }

    @Transactional
    public DownloadLinkResponse createDownloadLink(UUID statementId, String customerId,
            int expiryMinutes, int maxDownloads, String baseUrl) {
        int capped = Math.min(expiryMinutes, props.getToken().getMaxExpiryMinutes());
        Statement stmt = statementRepository.findByIdAndCustomerIdAndStatusNot(statementId, customerId, StatementStatus.DELETED)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Statement not found"));
        if (!storageService.exists(stmt.getFilePath())) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "File not found in storage");
        }
        TokenService.TokenData tokenData = tokenService.createDownloadToken(statementId, customerId, capped, maxDownloads);
        String tokenHash = tokenService.hashToken(tokenData.token());

        DownloadToken downloadToken = DownloadToken.builder()
            .statement(stmt).tokenHash(tokenHash).customerId(customerId)
            .expiresAt(tokenData.expiresAt()).maxDownloads(maxDownloads).build();
        downloadTokenRepository.save(downloadToken);

        String url = baseUrl + "/api/v1/download/" + tokenData.token();
        return new DownloadLinkResponse(statementId, url, tokenData.expiresAt(), maxDownloads, tokenData.token());
    }

    @Transactional
    public record FileDownload(byte[] content, String filename, String contentType) {}

    @Transactional
    public FileDownload processDownload(String token, String ipAddress) throws IOException {
        Claims claims = tokenService.verifyToken(token);
        if (claims == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired download token");
        }
        String tokenHash = tokenService.hashToken(token);
        DownloadToken downloadToken = downloadTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token not found"));

        if (downloadToken.getExpiresAt().isBefore(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Download token has expired");
        }
        if (downloadToken.getDownloadCount() >= downloadToken.getMaxDownloads()) {
            throw new ResponseStatusException(HttpStatus.GONE, "Download link has been exhausted");
        }

        Statement stmt = downloadToken.getStatement();
        if (!storageService.exists(stmt.getFilePath())) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "File not found in storage");
        }

        downloadToken.setDownloadCount(downloadToken.getDownloadCount() + 1);
        if (downloadToken.getDownloadCount() >= downloadToken.getMaxDownloads()) {
            downloadToken.setUsed(true);
            downloadToken.setUsedAt(LocalDateTime.now(ZoneOffset.UTC));
        }
        if (ipAddress != null) downloadToken.setIpAddress(ipAddress);
        downloadTokenRepository.save(downloadToken);

        log.info("Serving download: {} for customer: {} from IP: {}", stmt.getOriginalFilename(), downloadToken.getCustomerId(), ipAddress);
        byte[] content = storageService.readFile(stmt.getFilePath());
        return new FileDownload(content, stmt.getOriginalFilename(), stmt.getContentType());
    }

    @Transactional
    public boolean deleteStatement(UUID id, String customerId) {
        return statementRepository.findByIdAndCustomerIdAndStatusNot(id, customerId, StatementStatus.DELETED)
            .map(stmt -> {
                stmt.setStatus(StatementStatus.DELETED);
                storageService.deleteFile(stmt.getFilePath());
                statementRepository.save(stmt);
                return true;
            }).orElse(false);
    }

    private StatementResponse toResponse(Statement s) {
        return new StatementResponse(s.getId(), s.getCustomerId(), s.getAccountId(),
            s.getOriginalFilename(), s.getFileSize(), s.getContentType(), s.getChecksum(),
            s.getPeriodType(), s.getPeriodStart(), s.getPeriodEnd(),
            s.getStatus(), s.getDescription(), s.getCreatedAt(), s.getUpdatedAt());
    }
}
