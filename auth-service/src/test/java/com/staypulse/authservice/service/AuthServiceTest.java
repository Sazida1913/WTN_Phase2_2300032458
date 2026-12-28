package com.staypulse.authservice.service;

import com.staypulse.authservice.dto.AuthResponse;
import com.staypulse.authservice.dto.LoginRequest;
import com.staypulse.authservice.dto.RegisterRequest;
import com.staypulse.authservice.dto.UserProfileResponse;
import com.staypulse.authservice.entity.User;
import com.staypulse.authservice.exception.EmailAlreadyExistsException;
import com.staypulse.authservice.repository.UserRepository;
import com.staypulse.authservice.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthenticationManager authenticationManager;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        String secret = Base64.getEncoder().encodeToString(
                "staypulse-auth-service-unit-test-secret-key-256-bits!".getBytes(StandardCharsets.UTF_8)
        );
        jwtService = new JwtService(secret, 3_600_000L);
        authService = new AuthService(userRepository, passwordEncoder, authenticationManager, jwtService);
    }

    @Test
    void registerHashesPasswordNormalizesEmailAndForcesCustomerRole() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(false);

        RegisterRequest request = new RegisterRequest(
                "  Asha Rao  ",
                "  ASHA@Example.com ",
                "StrongPass123",
                " 9876543210 "
        );

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User saved = captor.getValue();
        assertEquals("Asha Rao", saved.getName());
        assertEquals("asha@example.com", saved.getEmail());
        assertEquals("9876543210", saved.getPhone());
        assertEquals("CUSTOMER", saved.getRole());
        assertNotEquals("StrongPass123", saved.getPassword());
        assertTrue(passwordEncoder.matches("StrongPass123", saved.getPassword()));
    }

    @Test
    void registerThrowsConflictWhenEmailAlreadyExists() {
        when(userRepository.existsByEmail("asha@example.com")).thenReturn(true);

        RegisterRequest request = new RegisterRequest(
                "Asha",
                "asha@example.com",
                "StrongPass123",
                "9876543210"
        );

        assertThrows(EmailAlreadyExistsException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginReturnsSignedTokenAndProfileWithoutPassword() {
        User user = new User();
        user.setId(7L);
        user.setName("Asha Rao");
        user.setEmail("asha@example.com");
        user.setPassword(passwordEncoder.encode("StrongPass123"));
        user.setPhone("9876543210");
        user.setRole("CUSTOMER");

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(new UsernamePasswordAuthenticationToken("asha@example.com", null));
        when(userRepository.findByEmail("asha@example.com")).thenReturn(Optional.of(user));

        AuthResponse response = authService.login(new LoginRequest(" ASHA@example.com ", "StrongPass123"));

        assertEquals("Bearer", response.tokenType());
        assertEquals(3600L, response.expiresIn());
        assertEquals("asha@example.com", jwtService.extractEmail(response.token()));
        assertEquals("Asha Rao", response.user().name());
        assertEquals("CUSTOMER", response.user().role());
        assertEquals("9876543210", response.user().phone());
    }

    @Test
    void loginPropagatesBadCredentials() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(new LoginRequest("asha@example.com", "WrongPass"))
        );
    }

    @Test
    void getCurrentUserProfileReturnsExpectedFields() {
        User user = new User();
        user.setId(11L);
        user.setName("Vikram");
        user.setEmail("vikram@example.com");
        user.setPassword("hashed-secret");
        user.setPhone("9988776655");
        user.setRole("MANAGER");

        when(userRepository.findByEmail("vikram@example.com")).thenReturn(Optional.of(user));

        UserProfileResponse profile = authService.getCurrentUserProfile("VIKRAM@example.com");
        assertEquals(11L, profile.id());
        assertEquals("Vikram", profile.name());
        assertEquals("vikram@example.com", profile.email());
        assertEquals("9988776655", profile.phone());
        assertEquals("MANAGER", profile.role());
    }
}
