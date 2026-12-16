package com.hr_management.DTO;

public record AuthResponse(String token, String refreshToken, String role) {}