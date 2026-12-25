package com.openhcms.security;

import com.openhcms.config.AppProperties;
import com.openhcms.permission.entity.Permission;
import com.openhcms.role.entity.Role;
import com.openhcms.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = "unit-test-secret-key-with-more-than-32-bytes-12345";

    private AppProperties createProps(String secret, long expirationMs) {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret(secret);
        props.getJwt().setAccessTokenExpirationMs(expirationMs);
        props.getJwt().setIssuer("openhcms-unit");
        return props;
    }

    private OpenHcmsUserDetails sampleUser() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 42L);
        user.setEmail("doctor@example.org");
        user.setPasswordHash("hashed");
        user.setActive(true);
        user.setTokenVersion(3);
        Role role = new Role();
        role.setCode("DOCTOR");
        role.setActive(true);
        Permission perm = org.mockito.Mockito.mock(Permission.class);
        org.mockito.Mockito.when(perm.getCode()).thenReturn("patient:read");
        role.setPermissions(Set.of(perm));
        user.setRoles(Set.of(role));
        return OpenHcmsUserDetails.from(user);
    }

    @Test
    void rejectsWeakSecret() {
        assertThatThrownBy(() -> new JwtService(createProps("too-short", 60_000L), Clock.systemUTC()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    void generatesAndValidatesTokenClaims() {
        Instant fixed = Instant.parse("2026-12-25T10:00:00Z");
        JwtService jwtService = new JwtService(createProps(TEST_SECRET, 900_000L), Clock.fixed(fixed, ZoneOffset.UTC));

        String token = jwtService.generateAccessToken(sampleUser());
        Claims claims = jwtService.parseAndValidate(token);

        assertThat(claims.getSubject()).isEqualTo("doctor@example.org");
        assertThat(claims.get(JwtService.CLAIM_USER_ID, Number.class).longValue()).isEqualTo(42L);
        assertThat(claims.get(JwtService.CLAIM_TOKEN_VERSION, Number.class).intValue()).isEqualTo(3);
        assertThat(claims.getIssuer()).isEqualTo("openhcms-unit");
    }

    @Test
    void rejectsExpiredToken() {
        Instant issuedAt = Instant.parse("2026-12-25T10:00:00Z");
        JwtService issuer = new JwtService(createProps(TEST_SECRET, 60_000L), Clock.fixed(issuedAt, ZoneOffset.UTC));
        String token = issuer.generateAccessToken(sampleUser());

        Instant later = issuedAt.plusSeconds(120);
        JwtService verifier = new JwtService(createProps(TEST_SECRET, 60_000L), Clock.fixed(later, ZoneOffset.UTC));
        assertThatThrownBy(() -> verifier.parseAndValidate(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rejectsTamperedToken() {
        JwtService jwtService = new JwtService(createProps(TEST_SECRET, 60_000L), Clock.systemUTC());
        String token = jwtService.generateAccessToken(sampleUser());
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("aa") ? "bb" : "aa");

        assertThatThrownBy(() -> jwtService.parseAndValidate(tampered))
                .isInstanceOf(JwtException.class);
    }
}
