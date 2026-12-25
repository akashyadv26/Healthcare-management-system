package com.openhcms.role.repository;

import com.openhcms.role.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByRoleScopeAndCode(String roleScope, String code);

    @Query("""
            SELECT DISTINCT r FROM Role r
            LEFT JOIN FETCH r.permissions
            WHERE r.active = true AND (r.system = true OR r.organization.id = :orgId)
            ORDER BY r.system DESC, r.code ASC
            """)
    List<Role> findVisibleRolesForOrganization(@Param("orgId") Long organizationId);

    @Query("""
            SELECT DISTINCT r FROM Role r
            LEFT JOIN FETCH r.permissions
            WHERE r.active = true AND r.system = true
            ORDER BY r.code ASC
            """)
    List<Role> findAllSystemRoles();
}
