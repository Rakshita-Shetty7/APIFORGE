package com.apiforge.service;

import com.apiforge.audit.AuditService;
import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.entity.*;
import com.apiforge.mapper.DtoMapper;
import com.apiforge.repository.ApiKeyRepository;
import com.apiforge.repository.EnvironmentRepository;
import com.apiforge.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final EnvironmentRepository environmentRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final AccessControlService accessControl;
    private final AuditService auditService;
    private final DtoMapper mapper;

    public ProjectService(ProjectRepository projectRepository, EnvironmentRepository environmentRepository,
                          ApiKeyRepository apiKeyRepository, AccessControlService accessControl,
                          AuditService auditService, DtoMapper mapper) {
        this.projectRepository = projectRepository;
        this.environmentRepository = environmentRepository;
        this.apiKeyRepository = apiKeyRepository;
        this.accessControl = accessControl;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    public List<ProjectDto> listProjects() {
        User user = accessControl.getCurrentUser();
        List<Project> projects = user.getGlobalRole() == Role.ADMIN
                ? projectRepository.findAllByOrderByCreatedAtDesc()
                : projectRepository.findAccessibleByUserId(user.getId());
        return projects.stream().map(p -> toDto(p, user)).toList();
    }

    public ProjectDto getProject(Long id) {
        User user = accessControl.getCurrentUser();
        accessControl.requireProjectRead(user, id);
        Project project = accessControl.getProjectOrThrow(id);
        return toDto(project, user);
    }

    @Transactional
    public ProjectDto createProject(CreateProjectRequest req) {
        User user = accessControl.getCurrentUser();
        accessControl.requireAdmin(user);

        String slug = generateUniqueSlug(req.name());
        Project project = new Project();
        project.setName(req.name().trim());
        project.setSlug(slug);
        project.setDescription(req.description());
        project.setOwner(user);
        project.setStatus(ProjectStatus.ACTIVE);
        project = projectRepository.save(project);

        auditService.record(user, project, "PROJECT_CREATED", "PROJECT", String.valueOf(project.getId()),
                "Created project '" + project.getName() + "' (" + project.getSlug() + ")");
        return toDto(project, user);
    }

    @Transactional
    public ProjectDto updateProject(Long id, UpdateProjectRequest req) {
        User user = accessControl.getCurrentUser();
        accessControl.requireAdmin(user);
        Project project = accessControl.getProjectOrThrow(id);

        project.setName(req.name().trim());
        project.setDescription(req.description());
        if (req.status() != null) {
            project.setStatus(req.status());
        }
        project = projectRepository.save(project);

        auditService.record(user, project, "PROJECT_UPDATED", "PROJECT", String.valueOf(project.getId()),
                "Updated project '" + project.getName() + "'");
        return toDto(project, user);
    }

    @Transactional
    public void archiveOrDeleteProject(Long id) {
        User user = accessControl.getCurrentUser();
        accessControl.requireAdmin(user);
        Project project = accessControl.getProjectOrThrow(id);
        project.setStatus(ProjectStatus.ARCHIVED);
        projectRepository.save(project);

        auditService.record(user, project, "PROJECT_ARCHIVED", "PROJECT", String.valueOf(project.getId()),
                "Archived project '" + project.getName() + "' (audit and usage history preserved)");
    }

    private ProjectDto toDto(Project p, User user) {
        Role role = accessControl.getEffectiveRole(user, p.getId());
        long envCount = environmentRepository.countByProjectId(p.getId());
        long keyCount = apiKeyRepository.countByProjectIdAndStatus(p.getId(), ApiKeyStatus.ACTIVE);
        return mapper.toProjectDto(p, role, envCount, keyCount);
    }

    private String generateUniqueSlug(String name) {
        String base = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (base.isBlank()) base = "project";
        String candidate = base;
        if (projectRepository.existsBySlug(candidate)) {
            candidate = base + "-" + UUID.randomUUID().toString().substring(0, 6);
        }
        return candidate;
    }
}
