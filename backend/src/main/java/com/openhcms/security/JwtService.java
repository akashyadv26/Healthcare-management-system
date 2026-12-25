package com.openhcms.security;

import com.openhcms.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    public static final String CLAIM_USER_ID = "uid";
    public static final String CLAIM_ORG_ID = "orgId";
    public static final String CLAIM_BRANCH_ID = "branchId";
    public static final String CLAIM_TOKEN_VERSION = "tv";
    public static final String CLAIM_PLATFORM_ADMIN = "pa";
    public static final String CLAIM_ROLES = "roles";

    private final SecretKey signingKey;
    private final String issuer;
    private final long accessTokenExpirationMs;
    private final Clock clock;

    public JwtService(AppProperties appProperties, Clock clock) {
        this(appProperties, clock, false);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public JwtService(AppProperties appProperties, Clock clock,
                      @org.springframework.beans.factory.annotation.Value("${openhcms.jwt.ephemeral-demo-key:false}") boolean ephemeralDemoKey) {
        String secret = appProperties.getJwt().getSecret();
        byte[] keyBytes;
        if ((secret == null || secret.isBlank()) && ephemeralDemoKey) {
            keyBytes = new byte[48];
            new java.security.SecureRandom().nextBytes(keyBytes);
        } else if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT secret (JWT_SECRET / openhcms.jwt.secret) must be configured with at least 32 bytes"
            );
        } else {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.issuer = appProperties.getJwt().getIssuer();
        this.accessTokenExpirationMs = appProperties.getJwt().getAccessTokenExpirationMs();
        this.clock = clock;
    }

    public String generateAccessToken(OpenHcmsUserDetails user) {
        Instant now = clock.instant();
        Instant expiry = now.plusMillis(accessTokenExpirationMs);

        var builder = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .subject(user.getEmail())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim(CLAIM_USER_ID, user.getUserId())
                .claim(CLAIM_TOKEN_VERSION, user.getTokenVersion())
                .claim(CLAIM_PLATFORM_ADMIN, user.isPlatformAdmin())
                .claim(CLAIM_ROLES, user.getRoleCodes());

        if (user.getOrganizationId() != null) {
            builder.claim(CLAIM_ORG_ID, user.getOrganizationId());
        }
        if (user.getBranchId() != null) {
            builder.claim(CLAIM_BRANCH_ID, user.getBranchId());
        }

        return builder.signWith(signingKey, Jwts.SIG.HS256).compact();
    }

    public Claims parseAndValidate(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(issuer)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getAccessTokenExpirationMs() {
        return accessTokenExpirationMs;
    }
}
