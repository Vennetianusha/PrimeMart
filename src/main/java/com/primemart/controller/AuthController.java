package com.primemart.controller;

import com.primemart.dto.Dtos.*;
import com.primemart.entity.User;
import com.primemart.service.AuthService;
import com.primemart.util.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;
    private final SecurityUtils securityUtils;

    public AuthController(AuthService authService, SecurityUtils securityUtils) {
        this.authService = authService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
    }

    @GetMapping("/auth/setup-status")
    public Map<String, Boolean> setupStatus() {
        return Map.of("adminSetupRequired", authService.isAdminSetupRequired());
    }

    @PostMapping("/auth/setup-admin")
    public ResponseEntity<UserInfoResponse> setupAdmin(@Valid @RequestBody AdminSetupRequest req,
                                                       HttpServletRequest httpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.setupInitialAdmin(req, httpRequest));
    }

    @PostMapping("/auth/register")
    public ResponseEntity<UserInfoResponse> register(@Valid @RequestBody RegisterRequest req,
                                                     HttpServletRequest httpRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerCustomer(req, httpRequest));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<UserInfoResponse> login(@Valid @RequestBody LoginRequest req,
                                                  HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.login(req, httpRequest));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest httpRequest) {
        authService.logout(httpRequest);
        return ResponseEntity.ok(Map.of("message", "Logged out successfully."));
    }

    @GetMapping("/auth/me")
    public ResponseEntity<UserInfoResponse> currentUser() {
        return securityUtils.getCurrentUserOptional()
                .map(u -> ResponseEntity.ok(authService.toUserInfo(u)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    @PutMapping("/customer/profile")
    public ResponseEntity<UserInfoResponse> updateProfile(@Valid @RequestBody ProfileUpdateRequest req) {
        User user = securityUtils.getCurrentUserOrThrow();
        return ResponseEntity.ok(authService.updateProfile(user, req));
    }
}
