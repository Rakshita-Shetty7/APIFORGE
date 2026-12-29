package com.apiforge.repository;

import com.apiforge.entity.Environment;
import com.apiforge.entity.EnvironmentStatus;
import com.apiforge.entity.EnvironmentType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface EnvironmentRepository extends JpaRepository<Environment, Long> {
    List<Environment> findByProjectIdOrderByCreatedAtAsc(Long projectId);
    Optional<Environment> findByProjectIdAndEnvironmentType(Long projectId, EnvironmentType environmentType);
    boolean existsByProjectIdAndEnvironmentType(Long projectId, EnvironmentType environmentType);
    long countByStatus(EnvironmentStatus status);
    long countByProjectId(Long projectId);
}
