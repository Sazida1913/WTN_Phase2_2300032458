package com.staypulse.authservice.controller;

import com.staypulse.authservice.config.SecurityConfig;
import com.staypulse.authservice.entity.User;
import com.staypulse.authservice.exception.GlobalExceptionHandler;
import com.staypulse.authservice.repository.UserRepository;
import com.staypulse.authservice.security.CustomUserDetailsService;
import com.staypulse.authservice.security.JwtAuthenticationFilter;
import com.staypulse.authservice.security.JwtService;
import com.staypulse.authservice.security.RestAccessDeniedHandler;
import com.staypulse.authservice.security.RestAuthenticationEntryPoint;
import com.staypulse.authservice.service.AuthService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {AuthController.class, UserController.class, TestController.class})
@Import({
        SecurityConfig.class,
        AuthService.class,
        CustomUserDetailsService.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=integration-test-jwt-secret-key-minimum-32-bytes-long-staypulse",
        "app.jwt.expiration-ms=3600000",
        "app.cors.allowed-origins=http://localhost:5173"
})
class AuthSecurityIntegrationTest {

    private static final String TEST_SECRET =
            "integration-test-jwt-secret-key-minimum-32-bytes-long-staypulse";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserRepository userRepository;

    private User customer;
    private User manager;
    private User admin;

    @BeforeEach
    void setUp() {
        customer = buildUser(1L, "Asha Rao", "customer@staypulse.com", "CustomerPass1", "9876543210", "CUSTOMER");
        manager = buildUser(2L, "Ravi Mehta", "manager@staypulse.com", "ManagerPass1", "9123456789", "MANAGER");
        admin = buildUser(3L, "Priya Nair", "admin@staypulse.com", "AdminPass1", "9000011111", "ADMIN");
    }

    private User buildUser(Long id, String name, String email, String rawPassword, String phone, String role) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setPhone(phone);
        user.setRole(role);
        user.setCreatedAt(LocalDateTime.of(2026, 1, 10, 10, 0));
        return user;
    }

    private String expiredTokenFor(User user) {
        return Jwts.builder()
                .setSubject(user.getEmail())
                .claim("uid", user.getId())
                .claim("role", user.getRole())
                .setIssuedAt(Date.from(Instant.now().minusSeconds(120)))
                .setExpiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();
    }

    @Test
    void testEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/test"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("StayPulse Backend")));
    }

    @Test
    void registerCreatesCustomerAndIgnoresClientSuppliedRole() throws Exception {
        when(userRepository.existsByEmail("newuser@staypulse.com")).thenReturn(false);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        when(userRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "New User",
                                  "email": "NewUser@StayPulse.com",
                                  "password": "Password123",
                                  "phone": "9876501234",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Registration successful"));

        User saved = captor.getValue();
        assertEquals("CUSTOMER", saved.getRole());
        assertEquals("newuser@staypulse.com", saved.getEmail());
        assertTrue(passwordEncoder.matches("Password123", saved.getPassword()));
    }

    @Test
    void registerRejectsDuplicateEmailWithConflict() throws Exception {
        when(userRepository.existsByEmail("customer@staypulse.com")).thenReturn(true);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate",
                                  "email": "customer@staypulse.com",
                                  "password": "Password123",
                                  "phone": "9876501234"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already registered"));
    }

    @Test
    void registerRejectsInvalidPayloadWithValidationErrors() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "email": "not-an-email",
                                  "password": "short",
                                  "phone": "abc"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists());
    }

    @Test
    void loginReturnsJwtAndProfileWithoutPassword() throws Exception {
        when(userRepository.findByEmail("customer@staypulse.com")).thenReturn(Optional.of(customer));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "CUSTOMER@staypulse.com",
                                  "password": "CustomerPass1"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.user.name").value("Asha Rao"))
                .andExpect(jsonPath("$.user.email").value("customer@staypulse.com"))
                .andExpect(jsonPath("$.user.phone").value("9876543210"))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void loginWorksEvenIfStaleExpiredTokenIsSent() throws Exception {
        when(userRepository.findByEmail("customer@staypulse.com")).thenReturn(Optional.of(customer));

        mockMvc.perform(post("/api/auth/login")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredTokenFor(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "customer@staypulse.com",
                                  "password": "CustomerPass1"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void loginRejectsWrongPasswordWith401() throws Exception {
        when(userRepository.findByEmail("customer@staypulse.com")).thenReturn(Optional.of(customer));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "customer@staypulse.com",
                                  "password": "WrongPassword"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void loginRejectsUnknownEmailWith401() throws Exception {
        when(userRepository.findByEmail("missing@staypulse.com")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "missing@staypulse.com",
                                  "password": "SomePassword"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void profileRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void profileRejectsExpiredTokenWithClearMessage() throws Exception {
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredTokenFor(customer)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Token has expired. Please log in again."));
    }

    @Test
    void profileRejectsTamperedToken() throws Exception {
        String validToken = jwtService.generateToken(customer);
        String tampered = validToken + "tampered";

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tampered))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid authentication token"));
    }

    @Test
    void profileReturnsAuthenticatedUserWithoutPassword() throws Exception {
        when(userRepository.findByEmail("customer@staypulse.com")).thenReturn(Optional.of(customer));
        String token = jwtService.generateToken(customer);

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.email").value("customer@staypulse.com"))
                .andExpect(jsonPath("$.phone").value("9876543210"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void profileRejectsValidTokenWhenUserNoLongerExists() throws Exception {
        when(userRepository.findByEmail("customer@staypulse.com")).thenReturn(Optional.empty());
        String token = jwtService.generateToken(customer);

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid authentication token"));
    }

    @Test
    void enforcesRoleBasedAccessForCustomerManagerAndAdmin() throws Exception {
        when(userRepository.findByEmail("customer@staypulse.com")).thenReturn(Optional.of(customer));
        when(userRepository.findByEmail("manager@staypulse.com")).thenReturn(Optional.of(manager));
        when(userRepository.findByEmail("admin@staypulse.com")).thenReturn(Optional.of(admin));

        String customerToken = jwtService.generateToken(customer);
        String managerToken = jwtService.generateToken(manager);
        String adminToken = jwtService.generateToken(admin);

        // CUSTOMER
        mockMvc.perform(get("/api/customer/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/manager/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // MANAGER
        mockMvc.perform(get("/api/customer/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/manager/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + managerToken))
                .andExpect(status().isForbidden());

        // ADMIN
        mockMvc.perform(get("/api/customer/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/manager/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void usesDatabaseRoleInsteadOfTokenRoleClaim() throws Exception {
        when(userRepository.findByEmail("customer@staypulse.com")).thenReturn(Optional.of(customer));

        String spoofedRoleToken = Jwts.builder()
                .setSubject("customer@staypulse.com")
                .claim("uid", 1L)
                .claim("role", "ADMIN")
                .setIssuedAt(Date.from(Instant.now()))
                .setExpiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)), SignatureAlgorithm.HS256)
                .compact();

        mockMvc.perform(get("/api/admin/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + spoofedRoleToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanListUsersAndUpdateRoleWhileOthersAreForbidden() throws Exception {
        when(userRepository.findByEmail("customer@staypulse.com")).thenReturn(Optional.of(customer));
        when(userRepository.findByEmail("admin@staypulse.com")).thenReturn(Optional.of(admin));
        when(userRepository.findAll(any(org.springframework.data.domain.Sort.class)))
                .thenReturn(java.util.List.of(customer, manager, admin));
        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(userRepository.findById(3L)).thenReturn(Optional.of(admin));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        String customerToken = jwtService.generateToken(customer);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("customer@staypulse.com"))
                .andExpect(jsonPath("$[0].password").doesNotExist());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/admin/users/1/role")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "role": "MANAGER" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MANAGER"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/admin/users/3/role")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "role": "CUSTOMER" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Admins cannot remove their own ADMIN role"));
    }

    @Test
    void authenticatedUserCanEditOwnNameAndPhoneOnly() throws Exception {
        when(userRepository.findByEmail("customer@staypulse.com")).thenReturn(Optional.of(customer));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        String customerToken = jwtService.generateToken(customer);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "New Name", "phone": "9999988888" }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Asha Updated", "phone": "9123409876", "role": "ADMIN" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Updated"))
                .andExpect(jsonPath("$.phone").value("9123409876"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }
}
