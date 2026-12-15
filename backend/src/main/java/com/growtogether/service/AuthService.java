package com.growtogether.service;

import com.growtogether.dto.AuthDtos.*;
import com.growtogether.entity.Role;
import com.growtogether.entity.User;
import com.growtogether.entity.UserProfile;
import com.growtogether.exception.BadRequestException;
import com.growtogether.exception.ResourceNotFoundException;
import com.growtogether.repository.UserProfileRepository;
import com.growtogether.repository.UserRepository;
import com.growtogether.security.CustomUserDetails;
import com.growtogether.security.JwtService;
import com.growtogether.security.TokenBlacklistService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;

    public AuthService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        TokenBlacklistService tokenBlacklistService
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BadRequestException("An account with this email already exists.");
        }
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new BadRequestException("This username is already taken.");
        }

        User user = new User();
        user.setUsername(request.username().trim().toLowerCase());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.USER);
        user.setEnabled(true);
        user.setLocked(false);
        user = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setFullName(request.fullName().trim());
        profile.setHeadline("Lifelong Learner on GrowTogether");
        profile.setBio("Excited to build habits, connect with peers, and grow every day.");
        profile.setSkills("Communication, Problem Solving");
        profile.setInterests("Personal Growth, Technology");
        profile = userProfileRepository.save(profile);
        user.setProfile(profile);

        CustomUserDetails details = new CustomUserDetails(user);
        String token = jwtService.generateToken(details);

        return new AuthResponse(token, "Bearer", toSummary(user, profile), "Registration successful! Welcome to GrowTogether.");
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.identifier().trim(), request.password())
        );

        CustomUserDetails details = (CustomUserDetails) authentication.getPrincipal();
        User user = userRepository.findById(details.getId())
            .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        UserProfile profile = userProfileRepository.findByUserId(user.getId()).orElse(null);

        String token = jwtService.generateToken(details);
        return new AuthResponse(token, "Bearer", toSummary(user, profile), "Login successful.");
    }

    public void logout(String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.substring(7).trim();
            try {
                tokenBlacklistService.revoke(token, jwtService.extractExpiration(token));
            } catch (Exception ignored) {
                // Already invalid/expired
            }
        }
    }

    @Transactional
    public Map<String, String> forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
            .orElseThrow(() -> new ResourceNotFoundException("No account found with that email address."));

        String resetToken = UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        user.setResetToken(resetToken);
        user.setResetTokenExpiry(LocalDateTime.now().plusMinutes(30));
        userRepository.save(user);

        // Local/demo environment returns the reset token in response because SMTP is not configured
        return Map.of(
            "message", "Password reset token generated (valid for 30 minutes). Note: Local demo mode displays the token directly since SMTP email is not configured.",
            "resetToken", resetToken
        );
    }

    @Transactional
    public Map<String, String> resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByResetToken(request.token().trim())
            .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token."));

        if (user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Reset token has expired. Please request a new one.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);

        return Map.of("message", "Password has been reset successfully. You can now log in.");
    }

    @Transactional
    public Map<String, String> changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        return Map.of("message", "Password updated successfully.");
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getCurrentUserSummary(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        return toSummary(user, profile);
    }

    private UserSummaryDto toSummary(User user, UserProfile profile) {
        return new UserSummaryDto(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getRole().name(),
            profile != null ? profile.getFullName() : user.getUsername(),
            profile != null ? profile.getHeadline() : "",
            profile != null ? profile.getAvatarUrl() : null,
            profile != null ? profile.getCurrentStreak() : 0,
            profile != null ? profile.getPoints() : 0
        );
    }
}
