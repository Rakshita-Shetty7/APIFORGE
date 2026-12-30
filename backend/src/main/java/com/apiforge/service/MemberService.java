package com.apiforge.service;

import com.apiforge.audit.AuditService;
import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.entity.*;
import com.apiforge.exception.ConflictException;
import com.apiforge.exception.ResourceNotFoundException;
import com.apiforge.mapper.DtoMapper;
import com.apiforge.repository.ProjectMemberRepository;
import com.apiforge.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class MemberService {
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControl;
    private final AuditService auditService;
    private final DtoMapper mapper;

    public MemberService(ProjectMemberRepository memberRepository, UserRepository userRepository,
                         AccessControlService accessControl, AuditService auditService, DtoMapper mapper) {
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.accessControl = accessControl;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    public List<ProjectMemberDto> listMembers(Long projectId) {
        User user = accessControl.getCurrentUser();
        accessControl.requireProjectRead(user, projectId);
        return memberRepository.findByProjectIdOrderByAssignedAtAsc(projectId)
                .stream().map(mapper::toMemberDto).toList();
    }

    @Transactional
    public ProjectMemberDto addMember(Long projectId, AddMemberRequest req) {
        User actor = accessControl.getCurrentUser();
        accessControl.requireAdmin(actor);
        Project project = accessControl.getProjectOrThrow(projectId);

        User target = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + req.email()));
        if (memberRepository.existsByProjectIdAndUserId(projectId, target.getId())) {
            throw new ConflictException("User is already a member of this project");
        }

        ProjectMember member = new ProjectMember();
        member.setProject(project);
        member.setUser(target);
        member.setRole(req.role());
        member = memberRepository.save(member);

        auditService.record(actor, project, "MEMBER_ADDED", "PROJECT_MEMBER", String.valueOf(member.getId()),
                "Assigned " + target.getEmail() + " as " + req.role() + " to project '" + project.getName() + "'");
        return mapper.toMemberDto(member);
    }

    @Transactional
    public ProjectMemberDto updateRole(Long projectId, Long userId, UpdateMemberRoleRequest req) {
        User actor = accessControl.getCurrentUser();
        accessControl.requireAdmin(actor);
        Project project = accessControl.getProjectOrThrow(projectId);

        ProjectMember member = memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Project member not found"));
        Role oldRole = member.getRole();
        member.setRole(req.role());
        member = memberRepository.save(member);

        auditService.record(actor, project, "MEMBER_ROLE_UPDATED", "PROJECT_MEMBER", String.valueOf(member.getId()),
                "Changed " + member.getUser().getEmail() + " role from " + oldRole + " to " + req.role());
        return mapper.toMemberDto(member);
    }

    @Transactional
    public void removeMember(Long projectId, Long userId) {
        User actor = accessControl.getCurrentUser();
        accessControl.requireAdmin(actor);
        Project project = accessControl.getProjectOrThrow(projectId);

        ProjectMember member = memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Project member not found"));
        String email = member.getUser().getEmail();
        memberRepository.delete(member);

        auditService.record(actor, project, "MEMBER_REMOVED", "PROJECT_MEMBER", String.valueOf(userId),
                "Removed " + email + " from project '" + project.getName() + "'");
    }
}
