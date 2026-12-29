package com.apiforge.audit;

import com.apiforge.entity.AuditLog;
import com.apiforge.entity.Project;
import com.apiforge.entity.User;
import com.apiforge.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {
    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(User actor, Project project, String action, String resourceType, String resourceId, String description) {
        AuditLog log = new AuditLog();
        log.setActorUser(actor);
        log.setProject(project);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        log.setDescription(description);
        auditLogRepository.save(log);
    }
}
