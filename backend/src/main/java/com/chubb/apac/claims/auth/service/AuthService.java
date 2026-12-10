package com.chubb.apac.claims.auth.service;

import com.chubb.apac.claims.auth.dto.AuthResponse;
import com.chubb.apac.claims.auth.dto.LoginRequest;
import com.chubb.apac.claims.auth.dto.RegisterRequest;
import com.chubb.apac.claims.auth.security.JwtService;
import com.chubb.apac.claims.auth.security.UserPrincipal;
import com.chubb.apac.claims.common.ApacMarket;
import com.chubb.apac.claims.common.exception.BusinessValidationException;
import com.chubb.apac.claims.user.dto.UserSummaryDto;
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessValidationException("An account with this email already exists");
        }

        ApacMarket market = ApacMarket.fromCode(request.getMarketCode());

        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .role(Role.CUSTOMER)
                .marketCode(market.getMarketCode())
                .phone(request.getPhone() != null ? request.getPhone().trim() : null)
                .active(true)
                .build();

        user = userRepository.save(user);
        log.info("Registered new customer user={} market={}", user.getEmail(), user.getMarketCode());

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresInMs(expirationMs)
                .user(UserSummaryDto.from(user))
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail().trim().toLowerCase(),
                        request.getPassword()
                )
        );
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtService.generateToken(principal);

        UserSummaryDto userSummary = UserSummaryDto.builder()
                .id(principal.getId())
                .email(principal.getEmail())
                .fullName(principal.getFullName())
                .role(principal.getRole())
                .marketCode(principal.getMarketCode())
                .build();

        log.info("User logged in: {} role={}", principal.getEmail(), principal.getRole());

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresInMs(expirationMs)
                .user(userSummary)
                .build();
    }
}
