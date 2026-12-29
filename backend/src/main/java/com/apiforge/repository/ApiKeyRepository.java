package com.apiforge.repository;

import com.apiforge.entity.ApiKey;
import com.apiforge.entity.ApiKeyStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {
    List<ApiKey> findByProjectIdOrderByCreatedAtDesc(Long projectId);
    Optional<ApiKey> findByKeyPrefix(String keyPrefix);
    long countByStatus(ApiKeyStatus status);
    long countByProjectIdAndStatus(Long projectId, ApiKeyStatus status);
}
