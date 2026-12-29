package com.apiforge.service;

import com.apiforge.entity.Project;
import com.apiforge.entity.ProjectMember;
import com.apiforge.entity.Role;
import com.apiforge.entity.User;
import com.apiforge.exception.ForbiddenException;
import com.apiforge.exception.ResourceNotFoundException;
import com.apiforge.repository.ProjectMemberRepository;
import com.apiforge.repository.ProjectRepository;
import com.apiforge.repository.UserRepository;
import com.apiforge.security.CustomUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AccessControlService {
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public AccessControlService(UserRepository userRepository, ProjectRepository projectRepository, ProjectMemberRepository projectMemberRepository) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            throw new ForbiddenException("Authentication required");
        }
        return userRepository.findById(details.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    public Project getProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found: " + projectId));
    }

    public Role getEffectiveRole(User user, Long projectId) {
        if (user.getGlobalRole() == Role.ADMIN) {
            return Role.ADMIN;
        }
        Project project = getProjectOrThrow(projectId);
        if (project.getOwner().getId().equals(user.getId())) {
            return user.getGlobalRole();
        }
        return projectMemberRepository.findByProjectIdAndUserId(projectId, user.getId())
                .map(ProjectMember::getRole)
                .orElseThrow(() -> new ForbiddenException("You do not have access to project " + projectId));
    }

    public Role requireProjectRead(User user, Long projectId) {
        return getEffectiveRole(user, projectId);
    }

    public Role requireProjectWrite(User user, Long projectId) {
        Role role = getEffectiveRole(user, projectId);
        if (role == Role.VIEWER) {
            throw new ForbiddenException("Viewer role has read-only access");
        }
        return role;
    }

    public void requireAdmin(User user) {
        if (user.getGlobalRole() != Role.ADMIN) {
            throw new ForbiddenException("Administrator privileges required");
        }
    }
}
