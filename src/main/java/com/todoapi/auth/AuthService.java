package com.todoapi.auth;

import com.todoapi.auth.dto.AuthResponse;
import com.todoapi.auth.dto.LoginRequest;
import com.todoapi.auth.dto.RegisterRequest;
import com.todoapi.common.IdGenerator;
import com.todoapi.common.exception.ConflictException;
import com.todoapi.common.exception.UnauthorizedException;
import com.todoapi.config.JwtProperties;
import com.todoapi.config.LimitProperties;
import com.todoapi.user.User;
import com.todoapi.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final int REFRESH_TOKEN_BYTES = 32;
    private static final int MAX_ID_ATTEMPTS = 5;
    private static final int MAX_REFRESH_ATTEMPTS = 3;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties properties;
    private final LimitProperties limits;
    private final IdGenerator ids;
    private final String unknownUserPasswordHash;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository users,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            JwtProperties properties,
            LimitProperties limits,
            IdGenerator ids) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.properties = properties;
        this.limits = limits;
        this.ids = ids;
        this.unknownUserPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public AuthResponse register(RegisterRequest request) {
        String refreshToken = newOpaqueToken();
        User user = createUser(request, List.of(newSession(refreshToken, Instant.now())));
        return new AuthResponse(jwtTokenService.createAccessToken(user.getId()), refreshToken);
    }

    // The web UI signs in through its own session, so it creates accounts without issuing tokens.
    public void createAccount(RegisterRequest request) {
        createUser(request, List.of());
    }

    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(normalizeEmail(request.email())).orElse(null);
        // Always run one BCrypt comparison so response timing does not reveal whether the email
        // exists.
        String storedHash = user != null ? user.getPasswordHash() : unknownUserPasswordHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), storedHash);
        if (user == null || !passwordMatches) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return issueTokens(user.getId());
    }

    public AuthResponse refresh(String rawRefreshToken) {
        String presentedHash = hash(rawRefreshToken);
        for (int attempt = 0; attempt < MAX_REFRESH_ATTEMPTS; attempt++) {
            Instant now = Instant.now();
            User owner =
                    users.findSessionByTokenHash(presentedHash)
                            .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
            RefreshSession presented = owner.getSessions().get(0);
            if (presented.isRevoked()) {
                // A rotated token was presented again, so treat every session of this user as
                // compromised.
                users.revokeAllSessions(owner.getId(), now);
                throw new UnauthorizedException("Refresh token has been revoked");
            }
            if (presented.isExpired(now)) {
                throw new UnauthorizedException("Refresh token has expired");
            }
            String replacementToken = newOpaqueToken();
            // The write succeeds only while the presented session is still active. If another
            // request rotated it first, read the session again to find out why.
            if (users.rotateSession(
                    owner.getId(),
                    presentedHash,
                    newSession(replacementToken, now),
                    now,
                    limits.maxSessionsPerUser())) {
                return new AuthResponse(
                        jwtTokenService.createAccessToken(owner.getId()), replacementToken);
            }
        }
        throw new UnauthorizedException("Invalid refresh token");
    }

    public void logout(String rawRefreshToken) {
        users.revokeSession(hash(rawRefreshToken), Instant.now());
    }

    private User createUser(RegisterRequest request, List<RefreshSession> sessions) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }
        String passwordHash = passwordEncoder.encode(request.password());
        Instant now = Instant.now();
        for (int attempt = 1; ; attempt++) {
            User user =
                    new User(ids.next(), request.name().trim(), email, passwordHash, now, sessions);
            try {
                users.insert(user);
                return user;
            } catch (DuplicateKeyException ex) {
                // Either a concurrent registration took the email, or the new id collided with one
                // from another instance. The unique index on email is the final guard.
                if (users.existsByEmail(email)) {
                    throw new ConflictException("Email is already registered");
                }
                if (attempt == MAX_ID_ATTEMPTS) {
                    throw ex;
                }
            }
        }
    }

    private AuthResponse issueTokens(long userId) {
        Instant now = Instant.now();
        String refreshToken = newOpaqueToken();
        users.issueSession(userId, newSession(refreshToken, now), now, limits.maxSessionsPerUser());
        return new AuthResponse(jwtTokenService.createAccessToken(userId), refreshToken);
    }

    private RefreshSession newSession(String rawToken, Instant now) {
        return new RefreshSession(hash(rawToken), now, now.plus(properties.refreshTokenTtl()));
    }

    private String newOpaqueToken() {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
