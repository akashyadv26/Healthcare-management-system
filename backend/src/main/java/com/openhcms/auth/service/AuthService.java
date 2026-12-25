package com.openhcms.auth.service;

import com.openhcms.audit.entity.AuditOutcome;
import com.openhcms.audit.service.AuditLogService;
import com.openhcms.auth.dto.AuthResponse;
import com.openhcms.auth.dto.ChangePasswordRequest;
import com.openhcms.auth.dto.LoginRequest;
import com.openhcms.auth.dto.LogoutRequest;
import com.openhcms.auth.entity.RefreshToken;
import com.openhcms.auth.repository.RefreshTokenRepository;
import com.openhcms.config.AppProperties;
import com.openhcms.exception.AccountLockedException;
import com.openhcms.exception.BadRequestException;
import com.openhcms.exception.UnauthorizedException;
import com.openhcms.organization.entity.OrganizationStatus;
import com.openhcms.security.JwtService;
import com.openhcms.security.OpenHcmsUserDetails;
import com.openhcms.security.TokenHashUtils;
import com.openhcms.user.dto.UserProfileResponse;
import com.openhcms.user.entity.User;
import com.openhcms.user.mapper.UserMapper;
import com.openhcms.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;
    private final AppProperties appProperties;
    private final Clock clock;

    public AuthService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       UserMapper userMapper,
                       AuditLogService auditLogService,
                       AppProperties appProperties,
                       Clock clock) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
        this.auditLogService = auditLogService;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = {UnauthorizedException.class, AccountLockedException.class})
    public AuthResponse login(LoginRequest request, String ipAddress, String userAgent) {
        Instant now = clock.instant();
        String email = request.email().trim().toLowerCase();

        User user = userRepository.findWithAccessByEmail(email).orElse(null);
        if (user == null || !user.isActive()) {
            auditLogService.record(null, null, email, "LOGIN_FAILURE", "USER", null,
                    AuditOutcome.FAILURE, Map.of("reason", "invalid_credentials"), ipAddress, userAgent);
            throw new UnauthorizedException("Invalid email or password");
        }

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            auditLogService.record(orgId(user), user.getId(), user.getEmail(), "LOGIN_LOCKED", "USER",
                    String.valueOf(user.getId()), AuditOutcome.DENIED, Map.of("lockedUntil", user.getLockedUntil().toString()),
                    ipAddress, userAgent);
            throw new AccountLockedException("Account is temporarily locked due to repeated failed login attempts");
        }

        if (StringUtils.hasText(request.organizationSlug()) && !user.isPlatformAdmin()) {
            if (user.getOrganization() == null || !user.getOrganization().getSlug().equalsIgnoreCase(request.organizationSlug().trim())) {
                recordFailedAttempt(user, now, ipAddress, userAgent);
                throw new UnauthorizedException("Invalid email or password");
            }
        }

        if (user.getOrganization() != null && user.getOrganization().getStatus() != OrganizationStatus.ACTIVE && !user.isPlatformAdmin()) {
            auditLogService.record(orgId(user), user.getId(), user.getEmail(), "LOGIN_FAILURE", "USER",
                    String.valueOf(user.getId()), AuditOutcome.DENIED, Map.of("reason", "organization_inactive"),
                    ipAddress, userAgent);
            throw new UnauthorizedException("Organization account is not active");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            recordFailedAttempt(user, now, ipAddress, userAgent);
            throw new UnauthorizedException("Invalid email or password");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        userRepository.save(user);

        AuthResponse response = issueTokenPair(user, UUID.randomUUID().toString(), now, ipAddress, userAgent);
        auditLogService.record(orgId(user), user.getId(), user.getEmail(), "LOGIN_SUCCESS", "USER",
                String.valueOf(user.getId()), AuditOutcome.SUCCESS, null, ipAddress, userAgent);
        return response;
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(String rawRefreshToken, String ipAddress, String userAgent) {
        Instant now = clock.instant();
        String tokenHash = TokenHashUtils.sha256Hex(rawRefreshToken);

        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        User user = userRepository.findWithAccessById(stored.getUser().getId())
                .orElseThrow(() -> new UnauthorizedException("Account is no longer active"));

        if (stored.isRevoked()) {
            // Token reuse detected — revoke entire family immediately
            refreshTokenRepository.revokeFamily(stored.getFamilyId(), now);
            auditLogService.record(orgId(user), user.getId(), user.getEmail(), "TOKEN_REUSE_DETECTED", "REFRESH_TOKEN",
                    stored.getFamilyId(), AuditOutcome.DENIED, Map.of("familyRevoked", true), ipAddress, userAgent);
            throw new UnauthorizedException("Refresh token has already been used or revoked");
        }

        if (stored.isExpired(now) || !user.isActive() || (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now))) {
            stored.setRevokedAt(now);
            refreshTokenRepository.save(stored);
            throw new UnauthorizedException("Refresh token has expired");
        }

        String newRawRefresh = TokenHashUtils.generateOpaqueToken();
        String newHash = TokenHashUtils.sha256Hex(newRawRefresh);

        stored.setRevokedAt(now);
        stored.setReplacedByHash(newHash);
        refreshTokenRepository.save(stored);

        persistRefreshToken(user, newHash, stored.getFamilyId(), now, ipAddress, userAgent);
        OpenHcmsUserDetails details = OpenHcmsUserDetails.from(user);
        String accessToken = jwtService.generateAccessToken(details);

        return AuthResponse.bearer(
                accessToken,
                jwtService.getAccessTokenExpirationMs(),
                newRawRefresh,
                userMapper.toProfile(user)
        );
    }

    @Transactional
    public void logout(LogoutRequest request, Long authenticatedUserId, String ipAddress, String userAgent) {
        Instant now = clock.instant();
        if (request != null && request.revokeAll() && authenticatedUserId != null) {
            refreshTokenRepository.revokeAllForUser(authenticatedUserId, now);
            userRepository.findById(authenticatedUserId).ifPresent(user -> {
                user.setTokenVersion(user.getTokenVersion() + 1);
                userRepository.save(user);
                auditLogService.record(orgId(user), user.getId(), user.getEmail(), "LOGOUT_ALL_SESSIONS", "USER",
                        String.valueOf(user.getId()), AuditOutcome.SUCCESS, null, ipAddress, userAgent);
            });
            return;
        }

        if (request != null && StringUtils.hasText(request.refreshToken())) {
            String hash = TokenHashUtils.sha256Hex(request.refreshToken());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
                if (!token.isRevoked()) {
                    token.setRevokedAt(now);
                    refreshTokenRepository.save(token);
                }
                User user = token.getUser();
                auditLogService.record(orgId(user), user.getId(), user.getEmail(), "LOGOUT", "USER",
                        String.valueOf(user.getId()), AuditOutcome.SUCCESS, null, ipAddress, userAgent);
            });
        }
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUserProfile(Long userId) {
        User user = userRepository.findWithAccessById(userId)
                .orElseThrow(() -> new UnauthorizedException("User account not found"));
        return userMapper.toProfile(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request, String ipAddress, String userAgent) {
        User user = userRepository.findWithAccessById(userId)
                .orElseThrow(() -> new UnauthorizedException("User account not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            auditLogService.record(orgId(user), user.getId(), user.getEmail(), "PASSWORD_CHANGE_FAILURE", "USER",
                    String.valueOf(user.getId()), AuditOutcome.FAILURE, Map.of("reason", "wrong_current_password"),
                    ipAddress, userAgent);
            throw new BadRequestException("Current password is incorrect");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password");
        }

        Instant now = clock.instant();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(now);
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);

        refreshTokenRepository.revokeAllForUser(user.getId(), now);

        auditLogService.record(orgId(user), user.getId(), user.getEmail(), "PASSWORD_CHANGED", "USER",
                String.valueOf(user.getId()), AuditOutcome.SUCCESS, null, ipAddress, userAgent);
    }

    public AuthResponse issueTokenPairForNewUser(User user, String ipAddress, String userAgent) {
        return issueTokenPair(user, UUID.randomUUID().toString(), clock.instant(), ipAddress, userAgent);
    }

    private AuthResponse issueTokenPair(User user, String familyId, Instant now, String ipAddress, String userAgent) {
        OpenHcmsUserDetails details = OpenHcmsUserDetails.from(user);
        String accessToken = jwtService.generateAccessToken(details);
        String rawRefresh = TokenHashUtils.generateOpaqueToken();
        persistRefreshToken(user, TokenHashUtils.sha256Hex(rawRefresh), familyId, now, ipAddress, userAgent);
        return AuthResponse.bearer(
                accessToken,
                jwtService.getAccessTokenExpirationMs(),
                rawRefresh,
                userMapper.toProfile(user)
        );
    }

    private void persistRefreshToken(User user, String tokenHash, String familyId, Instant now, String ipAddress, String userAgent) {
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(tokenHash);
        token.setFamilyId(familyId);
        token.setIssuedAt(now);
        token.setExpiresAt(now.plusMillis(appProperties.getJwt().getRefreshTokenExpirationMs()));
        token.setIpAddress(ipAddress);
        token.setUserAgent(userAgent);
        refreshTokenRepository.save(token);
    }

    private void recordFailedAttempt(User user, Instant now, String ipAddress, String userAgent) {
        int maxAttempts = appProperties.getSecurity().getMaxFailedLoginAttempts();
        int lockMinutes = appProperties.getSecurity().getLockDurationMinutes();

        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= maxAttempts) {
            user.setLockedUntil(now.plus(Duration.ofMinutes(lockMinutes)));
            user.setFailedLoginAttempts(0);
            auditLogService.record(orgId(user), user.getId(), user.getEmail(), "ACCOUNT_LOCKED", "USER",
                    String.valueOf(user.getId()), AuditOutcome.DENIED,
                    Map.of("lockMinutes", lockMinutes), ipAddress, userAgent);
        } else {
            auditLogService.record(orgId(user), user.getId(), user.getEmail(), "LOGIN_FAILURE", "USER",
                    String.valueOf(user.getId()), AuditOutcome.FAILURE,
                    Map.of("reason", "invalid_credentials", "attempt", attempts), ipAddress, userAgent);
        }
        userRepository.save(user);
    }

    private Long orgId(User user) {
        return user.getOrganization() != null ? user.getOrganization().getId() : null;
    }
}
