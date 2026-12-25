package com.openhcms.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Validates Bearer JWTs, enforces active user & token_version match, and populates TenantContext.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final OpenHcmsUserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, OpenHcmsUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (StringUtils.hasText(authHeader) && authHeader.startsWith(BEARER_PREFIX)) {
                String token = authHeader.substring(BEARER_PREFIX.length()).trim();
                authenticateToken(token, request);
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private void authenticateToken(String token, HttpServletRequest request) {
        try {
            Claims claims = jwtService.parseAndValidate(token);
            Number userIdClaim = claims.get(JwtService.CLAIM_USER_ID, Number.class);
            Number tokenVersionClaim = claims.get(JwtService.CLAIM_TOKEN_VERSION, Number.class);
            if (userIdClaim == null || tokenVersionClaim == null) {
                return;
            }

            OpenHcmsUserDetails userDetails = userDetailsService.loadById(userIdClaim.longValue());
            if (!userDetails.isEnabled() || !userDetails.isAccountNonLocked()) {
                return;
            }
            if (userDetails.getTokenVersion() != tokenVersionClaim.intValue()) {
                log.debug("Rejected revoked token version for user {}", userDetails.getUserId());
                return;
            }

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities()
            );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);

            TenantContext.set(
                    userDetails.getUserId(),
                    userDetails.getOrganizationId(),
                    userDetails.isPlatformAdmin()
            );
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            SecurityContextHolder.clearContext();
            log.debug("JWT authentication failed: {}", ex.getMessage());
        }
    }
}
