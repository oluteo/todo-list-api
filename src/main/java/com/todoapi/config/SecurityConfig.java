package com.todoapi.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.todoapi.common.ErrorResponseWriter;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {

    // Browser pages sign in with a form and a session cookie, so CSRF protection stays on here.
    @Bean
    @Order(1)
    SecurityFilterChain uiSecurityFilterChain(HttpSecurity http) throws Exception {
        return http.securityMatcher("/ui/**")
                .authorizeHttpRequests(auth ->
                        auth.requestMatchers("/ui/login", "/ui/register", "/ui/assets/**")
                                .permitAll()
                                .anyRequest()
                                .authenticated())
                .formLogin(form ->
                        form.loginPage("/ui/login")
                                .loginProcessingUrl("/ui/login")
                                .usernameParameter("email")
                                .defaultSuccessUrl("/ui/todos")
                                .failureUrl("/ui/login?error")
                                .permitAll())
                .logout(logout ->
                        logout.logoutUrl("/ui/logout")
                                .logoutSuccessUrl("/ui/login?logout")
                                .permitAll())
                .build();
    }

    // This chain matches every request the UI chain does not, so it must run last.
    @Bean
    @Order(2)
    SecurityFilterChain securityFilterChain(HttpSecurity http, ErrorResponseWriter errors)
            throws Exception {
        AuthenticationEntryPoint unauthorized =
                (request, response, ex) -> {
                    response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                    errors.write(response, HttpStatus.UNAUTHORIZED, "Unauthorized");
                };
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(
                        session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth ->
                        auth.requestMatchers(
                                        HttpMethod.POST,
                                        "/register",
                                        "/login",
                                        "/refresh",
                                        "/logout")
                                .permitAll()
                                .requestMatchers("/error")
                                .permitAll()
                                .anyRequest()
                                .authenticated())
                // POST /logout must reach AuthController, not Spring Security's default logout
                // filter.
                .logout(logout -> logout.disable())
                .oauth2ResourceServer(oauth ->
                        oauth.jwt(Customizer.withDefaults()).authenticationEntryPoint(unauthorized))
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(unauthorized))
                .build();
    }

    @Bean
    JwtEncoder jwtEncoder(JwtProperties properties) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey(properties)));
    }

    @Bean
    JwtDecoder jwtDecoder(JwtProperties properties) {
        NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(signingKey(properties))
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
        return decoder;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    private static SecretKey signingKey(JwtProperties properties) {
        return new SecretKeySpec(
                properties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
