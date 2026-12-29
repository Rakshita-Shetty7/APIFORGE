package com.apiforge.repository;

import com.apiforge.entity.ApiUsageLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ApiUsageLogRepository extends JpaRepository<ApiUsageLog, Long>, JpaSpecificationExecutor<ApiUsageLog> {

    long countByProjectId(Long projectId);
    long countBySuccessTrue();
    long countBySuccessFalse();
    long countByProjectIdAndSuccessTrue(Long projectId);
    long countByProjectIdAndSuccessFalse(Long projectId);

    @Query("SELECT COALESCE(AVG(l.responseTimeMs), 0) FROM ApiUsageLog l")
    Double averageResponseTimeAll();

    @Query("SELECT COALESCE(AVG(l.responseTimeMs), 0) FROM ApiUsageLog l WHERE l.project.id = :projectId")
    Double averageResponseTimeByProject(@Param("projectId") Long projectId);

    @Query("SELECT l.statusCode, COUNT(l) FROM ApiUsageLog l GROUP BY l.statusCode ORDER BY l.statusCode")
    List<Object[]> countByStatusCodeAll();

    @Query("SELECT l.statusCode, COUNT(l) FROM ApiUsageLog l WHERE l.project.id = :projectId GROUP BY l.statusCode ORDER BY l.statusCode")
    List<Object[]> countByStatusCodeByProject(@Param("projectId") Long projectId);

    @Query("SELECT l.endpoint, COUNT(l), AVG(l.responseTimeMs) FROM ApiUsageLog l GROUP BY l.endpoint ORDER BY COUNT(l) DESC")
    List<Object[]> countByEndpointAll();

    @Query("SELECT l.endpoint, COUNT(l), AVG(l.responseTimeMs) FROM ApiUsageLog l WHERE l.project.id = :projectId GROUP BY l.endpoint ORDER BY COUNT(l) DESC")
    List<Object[]> countByEndpointByProject(@Param("projectId") Long projectId);

    @Query("SELECT e.environmentType, COUNT(l), SUM(CASE WHEN l.success = true THEN 1 ELSE 0 END) FROM ApiUsageLog l JOIN l.environment e GROUP BY e.environmentType")
    List<Object[]> countByEnvironmentAll();

    @Query("SELECT e.environmentType, COUNT(l), SUM(CASE WHEN l.success = true THEN 1 ELSE 0 END) FROM ApiUsageLog l JOIN l.environment e WHERE l.project.id = :projectId GROUP BY e.environmentType")
    List<Object[]> countByEnvironmentByProject(@Param("projectId") Long projectId);

    List<ApiUsageLog> findAllByOrderByCreatedAtAsc();
    List<ApiUsageLog> findByProjectIdOrderByCreatedAtAsc(Long projectId);
}
