package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.domain.Account;
import com.oaktree.estate.domain.Role;
import com.oaktree.estate.dto.AccountDto;
import com.oaktree.estate.dto.AuthResponse;
import com.oaktree.estate.dto.LoginRequest;
import com.oaktree.estate.dto.RegisterRequest;
import com.oaktree.estate.repository.AccountRepository;
import com.oaktree.estate.repository.PropertyRepository;
import com.oaktree.estate.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class AuthService {

    private static final int WELCOME_CREDITS = 5;

    private final AccountRepository accountRepository;
    private final PropertyRepository propertyRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final DtoMapper mapper;

    public AuthService(AccountRepository accountRepository,
                       PropertyRepository propertyRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       DtoMapper mapper) {
        this.accountRepository = accountRepository;
        this.propertyRepository = propertyRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mapper = mapper;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        String username = req.username().trim();
        if (req.confirmPassword() != null && !req.confirmPassword().equals(req.password())) {
            throw ApiException.badRequest("Password confirmation does not match.");
        }
        if (accountRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }
        if (accountRepository.existsByUsernameIgnoreCase(username)) {
            throw ApiException.conflict("That username is already taken.");
        }

        Account account = Account.builder()
                .firstName(req.firstName().trim())
                .lastName(req.lastName().trim())
                .username(username)
                .email(email)
                .password(passwordEncoder.encode(req.password()))
                .phone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim())
                .roles(new LinkedHashSet<>(Set.of(Role.AGENT.name())))
                .credits(WELCOME_CREDITS)
                .featured(false)
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build();
        Account saved = accountRepository.save(account);
        String token = jwtService.generateToken(saved.getId(), saved.getEmail(), saved.getRoles());
        return new AuthResponse(token, "Bearer", mapper.account(saved, 0));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        Account account = accountRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!passwordEncoder.matches(req.password(), account.getPassword())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        if (!account.isEnabled()) {
            throw ApiException.forbidden("This account has been disabled. Please contact support.");
        }
        String token = jwtService.generateToken(account.getId(), account.getEmail(), account.getRoles());
        long count = propertyRepository.countByAuthorId(account.getId());
        return new AuthResponse(token, "Bearer", mapper.account(account, count));
    }

    @Transactional(readOnly = true)
    public AccountDto me(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> ApiException.notFound("Account not found."));
        return mapper.account(account, propertyRepository.countByAuthorId(account.getId()));
    }
}
