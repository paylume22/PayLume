package com.workharbor.hr.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
@ConditionalOnProperty(prefix = "app.security.jwt", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(JwtSecurityConfig.Settings.class)
class JwtSecurityConfig {
    // Existing clients and deployed access tokens use these JWT identifiers.
    static final String ISSUER = "paylume-hr";
    static final String AUDIENCE = "paylume-api";

    @ConfigurationProperties("app.security.jwt")
    record Settings(String secret, Duration accessTtl, Duration refreshTtl) {
        Settings {
            if (accessTtl == null || refreshTtl == null || accessTtl.compareTo(Duration.ofSeconds(1)) < 0
                    || refreshTtl.compareTo(accessTtl) <= 0) {
                throw new IllegalArgumentException("JWT lifetimes must satisfy 1s <= access-ttl < refresh-ttl.");
            }
        }
    }

    @Bean
    SecretKey jwtSigningKey(Settings settings) {
        byte[] key = Base64.getDecoder().decode(settings.secret());
        if (key.length < 32) throw new IllegalArgumentException("WORKHARBOR_JWT_SECRET must encode at least 32 bytes.");
        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSigningKey) {
        var decoder = NimbusJwtDecoder.withSecretKey(jwtSigningKey).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(ISSUER),
                new JwtClaimValidator<List<String>>("aud", audience -> audience != null && audience.contains(AUDIENCE)),
                new JwtClaimValidator<Instant>("exp", expires -> expires != null && expires.isAfter(Instant.now()))));
        return decoder;
    }

    @Bean
    @Order(1)
    SecurityFilterChain bearerSecurity(HttpSecurity http, ApiTokenService tokens) throws Exception {
        var paths = PathPatternRequestMatcher.withDefaults();
        var api = paths.matcher("/api/**");
        var tokenRoutes = paths.matcher("/api/auth/**");
        http.securityMatcher(request -> tokenRoutes.matches(request) ||
                        (api.matches(request) && request.getHeader("Authorization") != null))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable) // This chain accepts explicit bearer credentials only.
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(routes -> {
                    routes.requestMatchers(HttpMethod.POST, "/api/auth/token", "/api/auth/refresh", "/api/auth/revoke").permitAll()
                            .requestMatchers("/api/login", "/api/logout", "/api/password", "/api/password/reset",
                                    "/api/register", "/api/registration/check").denyAll();
                    SecurityConfig.authorizeRoutes(routes);
                })
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(tokens::authenticateAccess)));
        return http.build();
    }
}
