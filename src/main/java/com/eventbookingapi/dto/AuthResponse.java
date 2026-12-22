package com.eventbookingapi.dto;

public record AuthResponse(
        String token,
        String email,
        String role
) {}

