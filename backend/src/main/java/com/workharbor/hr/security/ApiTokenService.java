package com.workharbor.hr.security;

import com.workharbor.hr.entity.AccountEntity;
import com.workharbor.hr.repository.AccountRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(prefix = "app.security.jwt", name = "enabled", havingValue = "true")
class ApiTokenService {
    record TokenPair(String accessToken, String refreshToken, String tokenType, long expiresIn,
                     OffsetDateTime refreshExpiresAt) {}

    private final SecureRandom random = new SecureRandom();
    private final AccountRepository accounts;
    private final ApiTokenSessions sessions;
    private final JwtEncoder encoder;
    private final JwtSecurityConfig.Settings settings;
    private final AuthenticationManager credentials;

    ApiTokenService(AccountRepository accounts, ApiTokenSessions sessions, JwtEncoder encoder,
                    JwtSecurityConfig.Settings settings, UserDetailsService users, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.encoder = encoder;
        this.settings = settings;
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(passwords);
        var manager = new ProviderManager(provider);
        // Compare the authenticated password hash with the latest account snapshot before issuing a session.
        manager.setEraseCredentialsAfterAuthentication(false);
        this.credentials = manager;
    }

    TokenPair login(String email, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) throw unauthorized();
        UserDetails identity;
        try {
            identity = (UserDetails) credentials.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, password)).getPrincipal();
        } catch (AuthenticationException failure) {
            throw unauthorized();
        }
        var account = accounts.findByEmailIgnoreCase(identity.getUsername())
                .filter(item -> !offboarded(item) && identity.getPassword().equals(item.getPasswordHash()))
                .orElseThrow(ApiTokenService::unauthorized);
        String id = UUID.randomUUID().toString();
        String refresh = newRefresh(id);
        var session = new ApiTokenSessions.Session(id, account.getId(), digest(refresh), digest(account.getPasswordHash()),
                account.getRole(), OffsetDateTime.now(ZoneOffset.UTC).plus(settings.refreshTtl()).truncatedTo(ChronoUnit.SECONDS));
        var pair = issue(session, refresh);
        sessions.removeExpired(account.getId());
        sessions.create(session);
        return pair;
    }

    TokenPair refresh(String token) {
        String presented = digest(token);
        var session = sessions.active(sessionId(token)).filter(candidate -> candidate.refreshHash().equals(presented))
                .orElseThrow(ApiTokenService::unauthorized);
        activeAccount(session).orElseThrow(ApiTokenService::unauthorized);
        String next = newRefresh(session.id());
        var pair = issue(session, next);
        if (!sessions.rotate(session.id(), presented, digest(next))) throw unauthorized();
        return pair;
    }

    void revoke(String token) {
        sessions.revoke(sessionId(token), digest(token));
    }

    JwtAuthenticationToken authenticateAccess(Jwt jwt) {
        String sessionId = jwt.getClaimAsString("sid");
        var account = sessions.active(sessionId).filter(session -> session.accountId().equals(jwt.getSubject()))
                .flatMap(this::activeAccount).orElseThrow(() -> new InvalidBearerTokenException("Session no longer valid"));
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole())), account.getEmail());
    }

    private Optional<AccountEntity> activeAccount(ApiTokenSessions.Session session) {
        return accounts.findById(session.accountId()).filter(account -> !offboarded(account)
                && session.accountRole().equals(account.getRole())
                && session.credentialHash().equals(digest(account.getPasswordHash())));
    }

    private TokenPair issue(ApiTokenSessions.Session session, String refresh) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiry = now.plus(settings.accessTtl());
        if (expiry.isAfter(session.expiresAt().toInstant())) expiry = session.expiresAt().toInstant();
        var claims = JwtClaimsSet.builder().issuer(JwtSecurityConfig.ISSUER).audience(List.of(JwtSecurityConfig.AUDIENCE))
                .subject(session.accountId()).id(UUID.randomUUID().toString()).claim("sid", session.id())
                .issuedAt(now).expiresAt(expiry).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        return new TokenPair(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), refresh, "Bearer",
                Duration.between(now, expiry).toSeconds(), session.expiresAt());
    }

    private String newRefresh(String id) {
        byte[] secret = new byte[32];
        random.nextBytes(secret);
        return id + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
    }

    private static String sessionId(String token) {
        if (token.length() != 80 || token.charAt(36) != '.') throw unauthorized();
        return token.substring(0, 36);
    }

    private static String digest(String data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static boolean offboarded(AccountEntity account) {
        return "OFFBOARDED".equals(account.getEmploymentStatus());
    }

    private static ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired credentials.");
    }
}
