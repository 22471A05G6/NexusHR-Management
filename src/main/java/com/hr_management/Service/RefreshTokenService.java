package com.hr_management.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.hr_management.Entity.RefreshToken;
import com.hr_management.Entity.UserAuth;
import com.hr_management.Repository.RefreshTokenRepository;

@Service
public class RefreshTokenService {

    public record Rotated(UserAuth user, String refreshToken) {}

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repo;
    private final long refreshDays;

    public RefreshTokenService(RefreshTokenRepository repo,
                               @Value("${jwt.refresh-days:7}") long refreshDays) {
        this.repo = repo;
        this.refreshDays = refreshDays;
    }

    // Creates a new refresh token and returns the raw value. Only its hash is stored.
    @Transactional
    public String issue(UserAuth user) {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        repo.save(RefreshToken.builder()
                .tokenHash(hash(raw))
                .user(user)
                .expiresAt(Instant.now().plus(refreshDays, ChronoUnit.DAYS))
                .revoked(false)
                .build());
        return raw;
    }

    // noRollbackFor: the "revoke everything" step must still be saved when we then throw a 401.
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public Rotated rotate(String raw) {
        RefreshToken stored = repo.findByTokenHash(hash(raw))
                .orElseThrow(() -> unauthorized("Invalid refresh token"));

        if (stored.isRevoked()) {
            repo.revokeAllForUser(stored.getUser().getId());
            throw unauthorized("Refresh token was already used. Please log in again");
        }
        if (stored.getExpiresAt().isBefore(Instant.now())) {
            throw unauthorized("Refresh token expired. Please log in again");
        }

        stored.setRevoked(true);
        String newRaw = issue(stored.getUser());
        return new Rotated(stored.getUser(), newRaw);
    }

    // Logout never reveals whether the token existed.
    @Transactional
    public void revoke(String raw) {
        repo.findByTokenHash(hash(raw)).ifPresent(t -> t.setRevoked(true));
    }

    private static ResponseStatusException unauthorized(String message) {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, message);
    }

    private static String hash(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}