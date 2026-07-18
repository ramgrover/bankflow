package com.bankflow.account.controller;

import com.bankflow.account.dto.AuthDtos.AuthResponse;
import com.bankflow.account.dto.AuthDtos.LoginRequest;
import com.bankflow.account.dto.AuthDtos.RegisterRequest;
import com.bankflow.account.dto.AuthDtos.UserResponse;
import com.bankflow.account.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Registration, login and current-user lookup")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new customer and open default accounts")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and receive a JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Current authenticated user (identity forwarded by the gateway)")
    public UserResponse me(@RequestHeader("X-User-Id") Long userId) {
        return authService.getUser(userId);
    }
}
