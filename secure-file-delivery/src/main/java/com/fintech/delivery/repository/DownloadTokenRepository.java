package com.fintech.delivery.repository;

import com.fintech.delivery.model.DownloadToken;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface DownloadTokenRepository extends JpaRepository<DownloadToken, UUID> {
    Optional<DownloadToken> findByTokenHash(String tokenHash);
}
