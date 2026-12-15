package com.growtogether.service;

import com.growtogether.dto.AuthDtos.*;
import com.growtogether.entity.Role;
import com.growtogether.entity.User;
import com.growtogether.entity.UserProfile;
import com.growtogether.exception.BadRequestException;
import com.growtogether.repository.UserProfileRepository;
import com.growtogether.repository.UserRepository;
import com.growtogether.security.CustomUserDetails;
import com.growtogether.security.JwtService;
import com.growtogether.security.TokenBlacklistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;
    @Mock private TokenBlacklistService tokenBlacklistService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setUsername("priya_dev");
        sampleUser.setEmail("priya@growtogether.app");
        sampleUser.setPasswordHash("hashed");
        sampleUser.setRole(Role.USER);
    }

    @Test
    void registerCreatesUserAndProfileWithJwt() {
        when(userRepository.existsByEmailIgnoreCase("priya@growtogether.app")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("priya_dev")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(userProfileRepository.save(any(UserProfile.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(any(CustomUserDetails.class))).thenReturn("jwt-token-123");

        AuthResponse response = authService.register(new RegisterRequest(
            "Priya Sharma", "priya_dev", "priya@growtogether.app", "Secret123"
        ));

        assertEquals("jwt-token-123", response.token());
        assertEquals("priya_dev", response.user().username());
        verify(passwordEncoder).encode("Secret123");
        verify(userProfileRepository).save(any(UserProfile.class));
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("priya@growtogether.app")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.register(new RegisterRequest(
            "Priya Sharma", "priya_dev", "priya@growtogether.app", "Secret123"
        )));
    }

    @Test
    void loginAuthenticatesAndReturnsToken() {
        CustomUserDetails details = new CustomUserDetails(sampleUser);
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(details);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(userProfileRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(jwtService.generateToken(details)).thenReturn("jwt-login-token");

        AuthResponse response = authService.login(new LoginRequest("priya_dev", "Secret123"));

        assertEquals("jwt-login-token", response.token());
        assertEquals("Bearer", response.tokenType());
    }

    @Test
    void logoutRevokesBearerToken() {
        Instant exp = Instant.now().plusSeconds(3600);
        when(jwtService.extractExpiration("abc.def.ghi")).thenReturn(exp);

        authService.logout("Bearer abc.def.ghi");

        verify(tokenBlacklistService).revoke("abc.def.ghi", exp);
    }
}
