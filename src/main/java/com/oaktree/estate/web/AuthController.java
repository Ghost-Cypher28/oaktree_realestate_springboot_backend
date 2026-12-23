package com.oaktree.estate.web;

import com.oaktree.estate.dto.AccountDto;
import com.oaktree.estate.dto.AuthResponse;
import com.oaktree.estate.dto.LoginRequest;
import com.oaktree.estate.dto.RegisterRequest;
import com.oaktree.estate.security.AccountPrincipal;
import com.oaktree.estate.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public AccountDto me(@AuthenticationPrincipal AccountPrincipal principal) {
        return authService.me(principal.getId());
    }
}
