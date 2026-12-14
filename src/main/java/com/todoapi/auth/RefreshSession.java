package com.todoapi.auth;

import java.time.Instant;

// One login session, embedded in the user's document. Only the SHA-256 hash of the token is stored.
public class RefreshSession {

    private String tokenHash;

    private Instant createdAt;

    private Instant expiresAt;

    private Instant revokedAt;

    protected RefreshSession() {}

    RefreshSession(String tokenHash, Instant createdAt, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
