package com.apiforge.service;

import com.apiforge.dto.AuthDtos.*;
import com.apiforge.entity.Role;
import com.apiforge.entity.User;
import com.apiforge.entity.UserStatus;
import com.apiforge.exception.ApiException;
import com.apiforge.exception.ConflictException;
import com.apiforge.mapper.DtoMapper;
import com.apiforge.repository.UserRepository;
import com.apiforge.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final DtoMapper mapper;
    private final AccessControlService accessControl;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       AuthenticationManager authenticationManager, DtoMapper mapper, AccessControlService accessControl) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.mapper = mapper;
        this.accessControl = accessControl;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        // Never allow public registration to self-assign ADMIN privileges
        user.setGlobalRole(Role.VIEWER);
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);

        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getGlobalRole());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), mapper.toUserDto(user));
    }

    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.password())
        );
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getGlobalRole());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), mapper.toUserDto(user));
    }

    public UserDto me() {
        return mapper.toUserDto(accessControl.getCurrentUser());
    }

    @Transactional
    public UserDto updateProfile(UpdateProfileRequest req) {
        User user = accessControl.getCurrentUser();
        user.setFullName(req.fullName().trim());
        return mapper.toUserDto(userRepository.save(user));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest req) {
        User user = accessControl.getCurrentUser();
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }
}
