package com.RentFlow.config;

import java.util.List;

import javax.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.Role;
import com.RentFlow.entity.User;
import com.RentFlow.enums.RoleType;
import com.RentFlow.repository.RoleRepository;
import com.RentFlow.repository.UserRepository;

@Component
public class SuperAdminInitializer {

    private final UserRepository userRepository;

    private final RoleRepository roleRepository;

    private final PasswordEncoder passwordEncoder;

    @Value("${rentflow.super-admin.email:}")
    private String superAdminEmail;

    @Value("${rentflow.super-admin.password:}")
    private String superAdminPassword;

    @Value("${rentflow.super-admin.phone:}")
    private String superAdminPhone;

    public SuperAdminInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository =
                userRepository;

        this.roleRepository =
                roleRepository;

        this.passwordEncoder =
                passwordEncoder;
    }

    @PostConstruct
    @Transactional
    public void initializeSuperAdmin() {

        // =====================================================
        // 1. Validate configuration
        // =====================================================

        if (superAdminEmail == null
                || superAdminEmail.trim().isEmpty()) {

            System.out.println(
                    "Super Admin initialization skipped: "
                            + "email is not configured.");

            return;
        }

        if (superAdminPassword == null
                || superAdminPassword.trim().isEmpty()) {

            System.out.println(
                    "Super Admin initialization skipped: "
                            + "password is not configured.");

            return;
        }

        if (superAdminPhone == null
                || superAdminPhone.trim().isEmpty()) {

            System.out.println(
                    "Super Admin initialization skipped: "
                            + "phone is not configured.");

            return;
        }

        // =====================================================
        // 2. Normalize configuration
        // =====================================================

        String email =
                superAdminEmail
                        .trim()
                        .toLowerCase();

        String phone =
                superAdminPhone
                        .trim();

        // =====================================================
        // 3. Find SUPER_ADMIN role
        // =====================================================

        Role superAdminRole =
                roleRepository
                        .findByName(
                                RoleType.SUPER_ADMIN)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "SUPER_ADMIN role not found. "
                                                + "Please insert SUPER_ADMIN role "
                                                + "into the database first."));

        // =====================================================
        // 4. Find SUPER_ADMIN by configured email
        //
        // Do NOT simply take the first SUPER_ADMIN.
        // The configured email identifies the bootstrap account.
        // =====================================================

        User superAdmin =
                userRepository
                        .findByEmail(email)
                        .orElse(null);

        // =====================================================
        // 5. Create SUPER_ADMIN if it does not exist
        // =====================================================

        if (superAdmin == null) {

            // -------------------------------------------------
            // Check email collision
            // -------------------------------------------------

            User existingEmailUser =
                    userRepository
                            .findByEmail(email)
                            .orElse(null);

            if (existingEmailUser != null) {

                throw new IllegalStateException(
                        "Cannot create SUPER_ADMIN. "
                                + "Email already belongs to another user: "
                                + email);
            }

            // -------------------------------------------------
            // Check phone collision
            // -------------------------------------------------

            User existingPhoneUser =
                    userRepository
                            .findByPhone(phone)
                            .orElse(null);

            if (existingPhoneUser != null) {

                throw new IllegalStateException(
                        "Cannot create SUPER_ADMIN. "
                                + "Phone already belongs to another user: "
                                + phone);
            }

            // -------------------------------------------------
            // Create platform administrator
            // -------------------------------------------------

            superAdmin =
                    new User();

            superAdmin.setFirstName(
                    "Super");

            superAdmin.setLastName(
                    "Admin");

            superAdmin.setEmail(
                    email);

            superAdmin.setPhone(
                    phone);

            superAdmin.setPassword(
                    passwordEncoder.encode(
                            superAdminPassword));

            superAdmin.setRole(
                    superAdminRole);

            /*
             * SUPER_ADMIN is platform-level.
             * It must never belong to a customer organization.
             */
            superAdmin.setOrganization(
                    null);

            superAdmin.setEnabled(
                    true);

            userRepository.save(
                    superAdmin);

            System.out.println(
                    "SUPER_ADMIN created successfully: "
                            + email);

            return;
        }

        // =====================================================
        // 6. Existing email belongs to another role
        // =====================================================

        if (superAdmin.getRole() == null
                || superAdmin.getRole().getName()
                        != RoleType.SUPER_ADMIN) {

            throw new IllegalStateException(
                    "Configured Super Admin email belongs to "
                            + "a non-SUPER_ADMIN user: "
                            + email);
        }

        boolean changed = false;

        // =====================================================
        // 7. Synchronize phone
        // =====================================================

        if (superAdmin.getPhone() == null
                || !superAdmin.getPhone()
                        .equals(phone)) {

            User phoneOwner =
                    userRepository
                            .findByPhone(phone)
                            .orElse(null);

            if (phoneOwner != null
                    && !phoneOwner.getId()
                            .equals(
                                    superAdmin.getId())) {

                throw new IllegalStateException(
                        "Cannot update SUPER_ADMIN phone. "
                                + "Phone already belongs to another user: "
                                + phone);
            }

            superAdmin.setPhone(
                    phone);

            changed = true;
        }

        // =====================================================
        // 8. Ensure correct role
        // =====================================================

        if (superAdmin.getRole() == null
                || superAdmin.getRole().getId() == null
                || !superAdmin.getRole().getId()
                        .equals(
                                superAdminRole.getId())) {

            superAdmin.setRole(
                    superAdminRole);

            changed = true;
        }

        // =====================================================
        // 9. SUPER_ADMIN must always be enabled
        // =====================================================

        if (!Boolean.TRUE.equals(
                superAdmin.getEnabled())) {

            superAdmin.setEnabled(
                    true);

            changed = true;
        }

        // =====================================================
        // 10. SUPER_ADMIN must never belong to organization
        // =====================================================

        if (superAdmin.getOrganization() != null) {

            superAdmin.setOrganization(
                    null);

            changed = true;
        }

        // =====================================================
        // IMPORTANT:
        //
        // DO NOT reset the password every application startup.
        //
        // The configured password is only used when creating
        // the initial SUPER_ADMIN.
        // =====================================================

        if (changed) {

            userRepository.save(
                    superAdmin);

            System.out.println(
                    "SUPER_ADMIN configuration synchronized successfully: "
                            + email);

        } else {

            System.out.println(
                    "SUPER_ADMIN already configured: "
                            + email);
        }
    }
}