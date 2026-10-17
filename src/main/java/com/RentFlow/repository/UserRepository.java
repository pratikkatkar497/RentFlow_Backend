package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.User;
import com.RentFlow.enums.RoleType;

public interface UserRepository
        extends JpaRepository<User, Long> {

    boolean existsByEmail(
            String email);

    boolean existsByPhone(
            String phone);

    Optional<User> findByPhone(
            String phone);

    /*
     * Authentication query.
     *
     * Role and organization are fetched together so JWT
     * authentication does not depend on lazy relationships
     * after the repository transaction is closed.
     */
    @Query("""
            SELECT u
            FROM User u
            JOIN FETCH u.role
            LEFT JOIN FETCH u.organization
            WHERE u.email = :email
            """)
    Optional<User> findByEmail(
            @Param("email") String email);

    long countByOrganizationId(
            Long organizationId);

    List<User> findByOrganizationId(
            Long organizationId);

    long countByRole_Name(
            RoleType roleName);

    long countByRole_NameAndEnabledTrue(
            RoleType roleName);

    List<User> findAllByOrderByIdDesc();

    List<User> findByRole_NameOrderByIdDesc(
            RoleType roleName);

    Optional<User> findFirstByRole_Name(
            RoleType roleName);
    
    @Query("""
            SELECT COUNT(u)
            FROM User u
            WHERE u.organization.id = :organizationId
              AND u.role.name IN :roles
              AND u.enabled = true
            """)
    long countStaffUsersByOrganizationId(
            @Param("organizationId") Long organizationId,
            @Param("roles") List<RoleType> roles);

    /*
     * Used when validating whether an organization already
     * has an OWNER even when organization.owner_id is NULL.
     */
    Optional<User>
            findFirstByOrganizationIdAndRole_Name(
                    Long organizationId,
                    RoleType roleName);
}