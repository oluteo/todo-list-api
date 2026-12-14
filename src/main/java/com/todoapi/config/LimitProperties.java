package com.todoapi.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// A user's to-dos and sessions share one MongoDB document, and MongoDB caps documents at 16 MB. The
// to-do limit keeps the largest possible document well under that cap.
@Validated
@ConfigurationProperties("app.limits")
public record LimitProperties(
        @Min(1) @Max(1500) int maxTodosPerUser, @Min(1) @Max(200) int maxSessionsPerUser) {}
