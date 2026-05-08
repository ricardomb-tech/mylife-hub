package com.rickmartinez.mylifehub.auth;

import com.rickmartinez.mylifehub.auth.dto.AuthResponse;
import com.rickmartinez.mylifehub.auth.dto.LoginRequest;
import com.rickmartinez.mylifehub.auth.dto.RegisterRequest;
import com.rickmartinez.mylifehub.common.exception.ResourceNotFoundException;
import com.rickmartinez.mylifehub.user.User;
import com.rickmartinez.mylifehub.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email already registered");
        }

        User user = User.builder()
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .name(request.name())
                .build();

        userRepository.save(user);
        log.info("Registered new user: {}", user.getEmail());

        String token = jwtService.generateToken(user);
        String refreshToken = createAndSaveRefreshToken(user);
        return new AuthResponse(token, refreshToken, user.getEmail(), user.getName());
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + request.email()));

        log.info("User logged in: {}", user.getEmail());
        String token = jwtService.generateToken(user);
        String refreshToken = createAndSaveRefreshToken(user);
        return new AuthResponse(token, refreshToken, user.getEmail(), user.getName());
    }

    @Transactional
    public AuthResponse refresh(String refreshTokenValue) {
        RefreshToken stored = refreshTokenRepository.findByToken(refreshTokenValue)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        if (stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(stored);
            throw new IllegalArgumentException("Refresh token expired");
        }

        User user = stored.getUser();
        refreshTokenRepository.delete(stored);

        String newToken = jwtService.generateToken(user);
        String newRefreshToken = createAndSaveRefreshToken(user);
        log.info("Refreshed token for user: {}", user.getEmail());
        return new AuthResponse(newToken, newRefreshToken, user.getEmail(), user.getName());
    }

    @Transactional
    public void logout(String refreshTokenValue) {
        refreshTokenRepository.findByToken(refreshTokenValue)
                .ifPresent(refreshTokenRepository::delete);
    }

    private String createAndSaveRefreshToken(User user) {
        String tokenValue = UUID.randomUUID().toString();
        RefreshToken refreshToken = RefreshToken.builder()
                .token(tokenValue)
                .user(user)
                .expiresAt(LocalDateTime.now().plusSeconds(refreshExpiration / 1000))
                .build();
        refreshTokenRepository.save(refreshToken);
        return tokenValue;
    }
}
