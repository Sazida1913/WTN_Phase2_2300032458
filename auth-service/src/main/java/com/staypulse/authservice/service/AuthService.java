package com.staypulse.authservice.service;

import com.staypulse.authservice.dto.AuthResponse;
import com.staypulse.authservice.dto.LoginRequest;
import com.staypulse.authservice.dto.RegisterRequest;
import com.staypulse.authservice.dto.UpdateProfileRequest;
import com.staypulse.authservice.dto.UserProfileResponse;
import com.staypulse.authservice.entity.User;
import com.staypulse.authservice.exception.EmailAlreadyExistsException;
import com.staypulse.authservice.exception.ResourceNotFoundException;
import com.staypulse.authservice.repository.UserRepository;
import com.staypulse.authservice.security.JwtService;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AuthService {

    private static final String DEFAULT_ROLE = "CUSTOMER";
    private static final Set<String> ALLOWED_ROLES = Set.of("CUSTOMER", "MANAGER", "ADMIN");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public void register(RegisterRequest request) {
        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("Email already registered");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setPhone(request.phone().trim());
        // Never trust any role supplied by clients; self-registration always assigns CUSTOMER.
        user.setRole(DEFAULT_ROLE);

        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password())
        );

        String authenticatedEmail = normalizeEmail(authentication.getName());
        User user = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        String token = jwtService.generateToken(user);
        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                UserProfileResponse.from(user)
        );
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUserProfile(String email) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateCurrentUserProfile(String email, UpdateProfileRequest request) {
        String normalizedEmail = normalizeEmail(email);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        // Only name and phone are editable; email, password, and role remain strictly protected.
        user.setName(request.name().trim());
        user.setPhone(request.phone().trim());
        return UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> listAllUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(UserProfileResponse::from)
                .toList();
    }

    @Transactional
    public UserProfileResponse updateUserRole(Long userId, String role, String actorEmail) {
        String normalizedRole = role.trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_ROLES.contains(normalizedRole)) {
            throw new IllegalArgumentException("Role must be CUSTOMER, MANAGER, or ADMIN");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getEmail().equalsIgnoreCase(normalizeEmail(actorEmail))
                && !"ADMIN".equals(normalizedRole)) {
            throw new IllegalArgumentException("Admins cannot remove their own ADMIN role");
        }

        user.setRole(normalizedRole);
        User saved = userRepository.save(user);
        return UserProfileResponse.from(saved);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
