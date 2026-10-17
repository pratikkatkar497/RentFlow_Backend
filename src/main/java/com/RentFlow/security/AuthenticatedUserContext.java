package com.RentFlow.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.RentFlow.entity.Organization;
import com.RentFlow.entity.User;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.UserRepository;

@Component
public class AuthenticatedUserContext {

    private final UserRepository userRepository;

    public AuthenticatedUserContext(
            UserRepository userRepository) {

        this.userRepository = userRepository;
    }

    /**
     * Returns the currently authenticated application User.
     *
     * We intentionally load the current User from the database
     * instead of trusting organization/role information supplied
     * by the frontend.
     */
    public User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            throw new IllegalStateException(
                    "No authenticated user found");
        }

        String email =
                authentication.getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Authenticated user no longer exists"));
    }

    /**
     * Current user's ID.
     */
    public Long getCurrentUserId() {

        return getCurrentUser().getId();
    }

    /**
     * Current user's organization.
     *
     * SUPER_ADMIN intentionally has no organization.
     */
    public Organization getCurrentOrganization() {

        User user = getCurrentUser();

        return user.getOrganization();
    }

    /**
     * Returns organization ID for normal organization users.
     *
     * Throws an exception for SUPER_ADMIN because a SUPER_ADMIN
     * is platform-level and has no single organization.
     */
    public Long getCurrentOrganizationId() {

        Organization organization =
                getCurrentOrganization();

        if (organization == null) {

            throw new IllegalStateException(
                    "Current user does not belong to an organization");
        }

        return organization.getId();
    }

    /**
     * Checks whether the current user is a SUPER_ADMIN.
     */
    public boolean isSuperAdmin() {

        User user = getCurrentUser();

        return user.getRole() != null
                && user.getRole().getName().name()
                        .equals("SUPER_ADMIN");
    }
}