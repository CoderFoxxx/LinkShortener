package me.twintailedfoxxx.linkshortener.identity.controller;

import me.twintailedfoxxx.linkshortener.identity.dto.AuthResponse;
import me.twintailedfoxxx.linkshortener.identity.dto.LoginRequest;
import me.twintailedfoxxx.linkshortener.identity.dto.RegisterRequest;
import me.twintailedfoxxx.linkshortener.identity.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/api/auth/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.ok(authService.register(registerRequest.username(), registerRequest.password()));
    }

    @PostMapping("/api/auth/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest loginRequest) {
        return ResponseEntity.ok(authService.login(loginRequest.username(), loginRequest.password()));
    }

    @PostMapping("/api/auth/refresh")
    public ResponseEntity<Map<String, String>> refresh(@RequestParam String refreshToken) {
        return ResponseEntity.ok(authService.refreshToken(refreshToken));
    }
}
