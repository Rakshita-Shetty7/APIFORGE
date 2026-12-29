package com.apiforge.repository;

import com.apiforge.entity.Project;
import com.apiforge.entity.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    Optional<Project> findBySlug(String slug);
    boolean existsBySlug(String slug);
    long countByStatus(ProjectStatus status);

    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN ProjectMember pm ON pm.project = p WHERE p.owner.id = :userId OR pm.user.id = :userId ORDER BY p.createdAt DESC")
    List<Project> findAccessibleByUserId(@Param("userId") Long userId);

    List<Project> findAllByOrderByCreatedAtDesc();
}
