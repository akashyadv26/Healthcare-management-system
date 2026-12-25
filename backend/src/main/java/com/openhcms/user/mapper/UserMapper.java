package com.openhcms.user.mapper;

import com.openhcms.branch.dto.BranchSummaryResponse;
import com.openhcms.branch.entity.Branch;
import com.openhcms.organization.dto.OrganizationSummaryResponse;
import com.openhcms.organization.entity.Organization;
import com.openhcms.permission.entity.Permission;
import com.openhcms.role.entity.Role;
import com.openhcms.user.dto.UserProfileResponse;
import com.openhcms.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserMapper {

    public UserProfileResponse toProfile(User user) {
        Organization org = user.getOrganization();
        OrganizationSummaryResponse orgDto = org == null ? null : new OrganizationSummaryResponse(
                org.getId(),
                org.getName(),
                org.getSlug(),
                org.getOrganizationType(),
                org.getDefaultLanguageCode(),
                org.getEnabledLanguages(),
                org.getTimezone(),
                org.getCurrency(),
                org.getStatus()
        );

        Branch branch = user.getDefaultBranch();
        BranchSummaryResponse branchDto = branch == null ? null : new BranchSummaryResponse(
                branch.getId(),
                branch.getName(),
                branch.getCode(),
                branch.isMainBranch(),
                branch.isActive()
        );

        List<String> roles = user.getRoles().stream()
                .filter(Role::isActive)
                .map(Role::getCode)
                .distinct()
                .sorted()
                .toList();

        List<String> permissions = user.getRoles().stream()
                .filter(Role::isActive)
                .flatMap(r -> r.getPermissions().stream())
                .map(Permission::getCode)
                .distinct()
                .sorted()
                .toList();

        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getPreferredLanguageCode(),
                user.isPlatformAdmin(),
                user.isActive(),
                user.getLastLoginAt(),
                orgDto,
                branchDto,
                roles,
                permissions
        );
    }
}
