
package com.RentFlow.service.Impl;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.OrganizationUserRequestDTO;
import com.RentFlow.dto.response.UserResponseDTO;
import com.RentFlow.entity.Role;
import com.RentFlow.entity.User;
import com.RentFlow.enums.RoleType;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.DuplicateResourceException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.RoleRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.OrganizationUserService;
import com.RentFlow.service.SubscriptionLimitService;

@Service
public class OrganizationUserServiceImpl implements OrganizationUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SubscriptionLimitService subscriptionLimitService;

    public OrganizationUserServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            SubscriptionLimitService subscriptionLimitService) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.subscriptionLimitService = subscriptionLimitService;
    }

    @Transactional
    @Override
    public UserResponseDTO addUser(OrganizationUserRequestDTO request) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException("Authentication is required");
        }

        String email = authentication.getName();

        User currentUser = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Current user not found"));

        // Only OWNER can add organization staff.
        if (currentUser.getRole() == null
                || currentUser.getRole().getName() != RoleType.OWNER) {
            throw new AccessDeniedException(
                    "Only OWNER can add organization users");
        }

        if (currentUser.getOrganization() == null) {
            throw new ResourceNotFoundException(
                    "Organization not found for current user");
        }

        Long organizationId = currentUser.getOrganization().getId();

        // Check subscription and staff limit.
        subscriptionLimitService.checkSubscriptionActive(organizationId);
        subscriptionLimitService.checkUserLimit(organizationId);

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists");
        }

        if (userRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("Phone number already exists");
        }

        // This endpoint only allows MANAGER creation.
        if (request.getRole() != RoleType.MANAGER) {
            throw new BadRequestException(
                    "Only MANAGER users can be created through this API");
        }

        Role role = roleRepository.findByName(request.getRole())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Role not found"));

        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);

        // Associate the new manager with the current owner's organization.
        user.setOrganization(currentUser.getOrganization());
        user.setEnabled(true);

        User savedUser = userRepository.save(user);

        return mapToUserResponse(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDTO> getOrganizationUsers() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException("Authentication is required");
        }

        String email = authentication.getName();

        User currentUser = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Current user not found"));

        // Only OWNER can view organization staff.
        if (currentUser.getRole() == null
                || currentUser.getRole().getName() != RoleType.OWNER) {
            throw new AccessDeniedException(
                    "Only OWNER can view organization staff");
        }

        if (currentUser.getOrganization() == null) {
            throw new BadRequestException(
                    "Your account is not associated with an organization");
        }

        Long organizationId = currentUser.getOrganization().getId();

        return userRepository.findByOrganizationId(organizationId)
                .stream()
                // Exclude tenants and any other roles.
                .filter(user -> user.getRole() != null
                        && user.getRole().getName() != null
                        && (user.getRole().getName() == RoleType.OWNER
                        || user.getRole().getName() == RoleType.MANAGER))
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    private UserResponseDTO mapToUserResponse(User user) {

        UserResponseDTO response = new UserResponseDTO();

        response.setId(user.getId());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());

        if (user.getRole() != null && user.getRole().getName() != null) {
            response.setRole(user.getRole().getName().name());
        }

        // Populate organization fields when the DTO supports them.
        if (user.getOrganization() != null) {
            response.setOrganizationId(user.getOrganization().getId());
            response.setOrganizationName(user.getOrganization().getName());
            response.setOrganizationSlug(user.getOrganization().getSlug());
        }

        return response;
    }
}
