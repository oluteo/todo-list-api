package com.todoapi.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.rate-limit")
public record RateLimitProperties(
        @NotNull @Valid Policy auth,
        @NotNull @Valid Policy api,
        @Positive long maxTrackedClients,
        @NotNull Duration idleExpiry) {

    public record Policy(@Positive int capacity, @Positive double refillPerMinute) {}
}
