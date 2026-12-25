package com.openhcms.user.repository;

import com.openhcms.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @Query("""
            SELECT u FROM User u
            LEFT JOIN FETCH u.organization
            LEFT JOIN FETCH u.defaultBranch
            LEFT JOIN FETCH u.roles r
            LEFT JOIN FETCH r.permissions
            WHERE LOWER(u.email) = LOWER(:email) AND u.deletedAt IS NULL
            """)
    Optional<User> findWithAccessByEmail(@Param("email") String email);

    @Query("""
            SELECT u FROM User u
            LEFT JOIN FETCH u.organization
            LEFT JOIN FETCH u.defaultBranch
            LEFT JOIN FETCH u.roles r
            LEFT JOIN FETCH r.permissions
            WHERE u.id = :id AND u.deletedAt IS NULL
            """)
    Optional<User> findWithAccessById(@Param("id") Long id);

    boolean existsByEmailIgnoreCase(String email);

    long countByPlatformAdminTrueAndDeletedAtIsNull();

    @Query("""
            SELECT DISTINCT u FROM User u
            LEFT JOIN FETCH u.organization
            LEFT JOIN FETCH u.defaultBranch
            LEFT JOIN FETCH u.roles r
            LEFT JOIN FETCH r.permissions
            WHERE u.organization.id = :orgId AND u.deletedAt IS NULL
            ORDER BY u.fullName ASC
            """)
    java.util.List<User> findAllWithAccessByOrganizationId(@Param("orgId") Long organizationId);
}
