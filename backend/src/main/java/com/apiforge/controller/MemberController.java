package com.apiforge.controller;

import com.apiforge.dto.ManagementDtos.*;
import com.apiforge.service.MemberService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{id}/members")
public class MemberController {
    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    public ResponseEntity<List<ProjectMemberDto>> list(@PathVariable Long id) {
        return ResponseEntity.ok(memberService.listMembers(id));
    }

    @PostMapping
    public ResponseEntity<ProjectMemberDto> add(@PathVariable Long id, @Valid @RequestBody AddMemberRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(memberService.addMember(id, req));
    }

    @PatchMapping("/{userId}")
    public ResponseEntity<ProjectMemberDto> updateRole(
            @PathVariable Long id,
            @PathVariable Long userId,
            @Valid @RequestBody UpdateMemberRoleRequest req) {
        return ResponseEntity.ok(memberService.updateRole(id, userId, req));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Map<String, String>> remove(@PathVariable Long id, @PathVariable Long userId) {
        memberService.removeMember(id, userId);
        return ResponseEntity.ok(Map.of("message", "Member removed"));
    }
}
