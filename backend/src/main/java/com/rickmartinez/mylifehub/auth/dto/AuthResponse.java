package com.rickmartinez.mylifehub.auth.dto;

public record AuthResponse(
        String token,
        String refreshToken,
        String email,
        String name
) {}
