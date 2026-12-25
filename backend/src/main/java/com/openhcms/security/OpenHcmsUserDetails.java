package com.openhcms.security;

import com.openhcms.permission.entity.Permission;
import com.openhcms.role.entity.Role;
import com.openhcms.user.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Spring Security principal carrying tenant identity, granular permissions, and token version.
 */
public class OpenHcmsUserDetails implements UserDetails {

    private final Long userId;
    private final String email;
    private final String passwordHash;
    private final Long organizationId;
    private final Long branchId;
    private final boolean platformAdmin;
    private final boolean active;
    private final Instant lockedUntil;
    private final int tokenVersion;
    private final Set<String> roleCodes;
    private final Set<String> permissionCodes;
    private final Collection<? extends GrantedAuthority> authorities;

    private OpenHcmsUserDetails(Long userId,
                                String email,
                                String passwordHash,
                                Long organizationId,
                                Long branchId,
                                boolean platformAdmin,
                                boolean active,
                                Instant lockedUntil,
                                int tokenVersion,
                                Set<String> roleCodes,
                                Set<String> permissionCodes,
                                Collection<? extends GrantedAuthority> authorities) {
        this.userId = userId;
        this.email = email;
        this.passwordHash = passwordHash;
        this.organizationId = organizationId;
        this.branchId = branchId;
        this.platformAdmin = platformAdmin;
        this.active = active;
        this.lockedUntil = lockedUntil;
        this.tokenVersion = tokenVersion;
        this.roleCodes = roleCodes;
        this.permissionCodes = permissionCodes;
        this.authorities = authorities;
    }

    public static OpenHcmsUserDetails from(User user) {
        Set<String> roleCodes = new LinkedHashSet<>();
        Set<String> permissionCodes = new LinkedHashSet<>();
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        for (Role role : user.getRoles()) {
            if (!role.isActive()) {
                continue;
            }
            roleCodes.add(role.getCode());
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getCode()));
            for (Permission permission : role.getPermissions()) {
                permissionCodes.add(permission.getCode());
                authorities.add(new SimpleGrantedAuthority(permission.getCode()));
            }
        }

        return new OpenHcmsUserDetails(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getOrganization() != null ? user.getOrganization().getId() : null,
                user.getDefaultBranch() != null ? user.getDefaultBranch().getId() : null,
                user.isPlatformAdmin(),
                user.isActive() && user.getDeletedAt() == null,
                user.getLockedUntil(),
                user.getTokenVersion(),
                roleCodes,
                permissionCodes,
                authorities
        );
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public Long getOrganizationId() {
        return organizationId;
    }

    public Long getBranchId() {
        return branchId;
    }

    public boolean isPlatformAdmin() {
        return platformAdmin;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }

    public Set<String> getRoleCodes() {
        return roleCodes;
    }

    public Set<String> getPermissionCodes() {
        return permissionCodes;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return lockedUntil == null || lockedUntil.isBefore(Instant.now());
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
