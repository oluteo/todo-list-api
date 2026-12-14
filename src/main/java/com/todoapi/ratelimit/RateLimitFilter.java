package com.todoapi.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.todoapi.common.ErrorResponseWriter;
import com.todoapi.config.RateLimitProperties;
import com.todoapi.config.RateLimitProperties.Policy;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> AUTH_PATHS =
            Set.of("/register", "/login", "/refresh", "/logout", "/ui/login", "/ui/register");

    private final Policy authPolicy;
    private final Policy apiPolicy;
    private final Cache<String, TokenBucket> buckets;
    private final ErrorResponseWriter errors;

    RateLimitFilter(RateLimitProperties properties, ErrorResponseWriter errors) {
        this.authPolicy = properties.auth();
        this.apiPolicy = properties.api();
        this.buckets =
                Caffeine.newBuilder()
                        .maximumSize(properties.maxTrackedClients())
                        .expireAfterAccess(properties.idleExpiry())
                        .build();
        this.errors = errors;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean authEndpoint = AUTH_PATHS.contains(request.getRequestURI());
        Policy policy = authEndpoint ? authPolicy : apiPolicy;
        String key = (authEndpoint ? "auth:" : "api:") + request.getRemoteAddr();
        TokenBucket bucket =
                buckets.get(
                        key,
                        ignored ->
                                new TokenBucket(
                                        policy.capacity(), policy.refillPerMinute() / 60.0));
        long retryAfterSeconds = bucket.tryConsume();
        if (retryAfterSeconds == 0) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        errors.write(response, HttpStatus.TOO_MANY_REQUESTS, "Too many requests");
    }
}
