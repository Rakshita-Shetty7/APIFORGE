package com.apiforge.dto;

import com.apiforge.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {
    public record RegisterRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 100) String password
    ) {}

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    public record UpdateProfileRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName
    ) {}

    public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 8, max = 100) String newPassword
    ) {}

    public record UserDto(
        Long id,
        String fullName,
        String email,
        Role globalRole,
        String status
    ) {}

    public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserDto user
    ) {}
}
