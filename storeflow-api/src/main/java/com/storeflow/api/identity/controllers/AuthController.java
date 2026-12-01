package com.storeflow.api.identity.controllers;

import com.storeflow.api.identity.dto.AuthResponse;
import com.storeflow.api.identity.dto.LoginRequest;
import com.storeflow.api.identity.dto.RegisterRequest;
import com.storeflow.api.identity.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request
    )
    {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    )
    {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public Map<String, Object> me(
            @AuthenticationPrincipal Jwt jwt
    )
    {
        return Map.of(
            "userId",
                Long.valueOf(jwt.getSubject()),
            "authenticated",
                true
        );
    }
}
