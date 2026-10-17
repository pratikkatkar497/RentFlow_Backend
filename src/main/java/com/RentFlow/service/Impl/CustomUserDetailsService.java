
package com.RentFlow.service.Impl;

import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Role;
import com.RentFlow.entity.User;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.repository.UserRepository;

@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(
            UserRepository userRepository) {

        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(
            String email)
            throws UsernameNotFoundException {

        if (email == null
                || email.trim().isEmpty()) {

            throw new UsernameNotFoundException(
                    "Email is required");
        }

        String normalizedEmail =
                email.trim().toLowerCase();

        User user =
                userRepository
                        .findByEmail(normalizedEmail)
                        .orElseThrow(() ->
                                new UsernameNotFoundException(
                                        "User not found"));

        /*
         * -----------------------------------------------------
         * USER STATUS
         * -----------------------------------------------------
         */

        if (!Boolean.TRUE.equals(
                user.getEnabled())) {

            throw new DisabledException(
                    "User account is disabled");
        }

        /*
         * -----------------------------------------------------
         * ROLE
         * -----------------------------------------------------
         */

        Role role = user.getRole();

        if (role == null
                || role.getName() == null) {

            throw new IllegalStateException(
                    "User has no valid role");
        }

        RoleType roleType =
                role.getName();

        /*
         * -----------------------------------------------------
         * SUPER ADMIN
         * -----------------------------------------------------
         *
         * SUPER_ADMIN is platform-level.
         * It must not belong to an organization.
         */

        if (roleType == RoleType.SUPER_ADMIN) {

            if (user.getOrganization() != null) {

                throw new IllegalStateException(
                        "SUPER_ADMIN cannot belong to an organization");
            }

        } else {

            /*
             * -------------------------------------------------
             * ORGANIZATION USER
             * -------------------------------------------------
             */

            Organization organization =
                    user.getOrganization();

            if (organization == null) {

                throw new IllegalStateException(
                        "Organization user has no organization");
            }

            /*
             * Organization lifecycle controls authentication.
             */

            OrganizationStatus status =
                    organization.getStatus();

            if (status == null) {

                throw new IllegalStateException(
                        "Organization has no status");
            }

            if (status != OrganizationStatus.ACTIVE) {

                throw new DisabledException(
                        "Organization is not active");
            }
        }

        /*
         * -----------------------------------------------------
         * SPRING SECURITY PRINCIPAL
         * -----------------------------------------------------
         */

        return org.springframework.security.core.userdetails.User
                .builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .authorities(
                        "ROLE_" + roleType.name())
                .disabled(false)
                .build();
    }
}
