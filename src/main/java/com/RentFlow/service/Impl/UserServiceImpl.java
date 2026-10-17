
package com.RentFlow.service.Impl;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.constant.SubscriptionConstants;
import com.RentFlow.dto.request.LoginRequestDTO;
import com.RentFlow.dto.request.RegisterRequestDTO;
import com.RentFlow.dto.response.LoginResponseDTO;
import com.RentFlow.dto.response.UserResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Role;
import com.RentFlow.entity.Subscription;
import com.RentFlow.entity.SubscriptionPlan;
import com.RentFlow.entity.User;
import com.RentFlow.enums.OrganizationStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.enums.SubscriptionStatus;
import com.RentFlow.exception.EmailAlreadyExistsException;
import com.RentFlow.exception.PhoneAlreadyExistsException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.OrganizationRepository;
import com.RentFlow.repository.RoleRepository;
import com.RentFlow.repository.SubscriptionPlanRepository;
import com.RentFlow.repository.SubscriptionRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.security.jwt.JwtUtil;
import com.RentFlow.service.UserService;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final OrganizationRepository organizationRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final JwtUtil jwtUtil;

    public UserServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            UserDetailsService userDetailsService,
            OrganizationRepository organizationRepository,
            SubscriptionRepository subscriptionRepository,
            SubscriptionPlanRepository subscriptionPlanRepository,
            JwtUtil jwtUtil) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.organizationRepository = organizationRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionPlanRepository = subscriptionPlanRepository;
        this.jwtUtil = jwtUtil;
    }

    // =========================================================
    // REGISTER OWNER + ORGANIZATION
    // =========================================================

    @Override
    @Transactional
    public UserResponseDTO register(RegisterRequestDTO request) {

        String email = normalizeEmail(request.getEmail());
        String phone = normalizePhone(request.getPhone());
        String organizationName =
                normalizeOrganizationName(request.getOrganizationName());

        // -----------------------------------------------------
        // Duplicate user checks
        // -----------------------------------------------------

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(
                    "Email already exists");
        }

        if (userRepository.existsByPhone(phone)) {
            throw new PhoneAlreadyExistsException(
                    "Phone number already exists");
        }

        // -----------------------------------------------------
        // OWNER role
        // -----------------------------------------------------

        Role ownerRole =
                roleRepository.findByName(RoleType.OWNER)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "OWNER role not found"));

        // -----------------------------------------------------
        // Create organization
        // -----------------------------------------------------

        Organization organization = new Organization();

        organization.setName(organizationName);
        organization.setSlug(generateUniqueSlug(organizationName));
        organization.setStatus(
                OrganizationStatus.ACTIVE
        );

        Organization savedOrganization =
                organizationRepository.save(organization);

        // -----------------------------------------------------
        // Find FREE subscription plan
        // -----------------------------------------------------

        SubscriptionPlan freePlan =
                subscriptionPlanRepository
                        .findByName(
                                SubscriptionConstants.FREE_PLAN)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "FREE subscription plan not found"));

        if (!Boolean.TRUE.equals(freePlan.getActive())) {
            throw new IllegalStateException(
                    "FREE subscription plan is inactive");
        }

        // -----------------------------------------------------
        // Create FREE subscription
        // -----------------------------------------------------

        Subscription subscription = new Subscription();

        LocalDateTime startDate = LocalDateTime.now();

        subscription.setOrganization(savedOrganization);
        subscription.setPlan(freePlan);
        subscription.setPrice(
                freePlan.getPrice() != null
                        ? freePlan.getPrice()
                        : java.math.BigDecimal.ZERO);

        subscription.setStartDate(startDate);

        /*
         * FREE plan is treated as an initial platform subscription.
         * Commercial paid-plan renewal logic is handled separately
         * by SubscriptionService.
         */
        subscription.setEndDate(
                startDate.plusYears(100));

        subscription.setStatus(
                SubscriptionStatus.ACTIVE);

        subscription.setAutoRenew(false);
        subscription.setRenewalDate(null);

        subscriptionRepository.save(subscription);

        // -----------------------------------------------------
        // Create OWNER user
        // -----------------------------------------------------

        User user = new User();

        user.setFirstName(
                request.getFirstName().trim());

        user.setLastName(
                request.getLastName().trim());

        user.setEmail(email);
        user.setPhone(phone);

        user.setPassword(
                passwordEncoder.encode(
                        request.getPassword()));

        user.setEnabled(true);
        user.setRole(ownerRole);
        user.setOrganization(savedOrganization);

        User savedUser =
                userRepository.save(user);

        // -----------------------------------------------------
        // Set primary owner
        // -----------------------------------------------------

        savedOrganization.setOwner(savedUser);

        organizationRepository.save(savedOrganization);

        // -----------------------------------------------------
        // Build response
        // -----------------------------------------------------

        return buildUserResponse(
                savedUser,
                savedOrganization);
    }

    // =========================================================
    // LOGIN
    // =========================================================

    @Override
    public LoginResponseDTO login(
            LoginRequestDTO request) {

        String email =
                normalizeEmail(request.getEmail());

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.getPassword()));

        User user =
                userRepository.findByEmail(email)
                        .orElseThrow(() ->
                                new UsernameNotFoundException(
                                        "User not found"));

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new UsernameNotFoundException(
                    "User account is disabled");
        }

        UserDetails userDetails =
                userDetailsService
                        .loadUserByUsername(email);

        String token =
                jwtUtil.generateToken(userDetails);

        LoginResponseDTO response =
                new LoginResponseDTO();

        response.setMessage("Login Successful");
        response.setEmail(user.getEmail());

        response.setRole(
                user.getRole()
                        .getName()
                        .name());

        response.setToken(token);

        return response;
    }

    // =========================================================
    // USER RESPONSE
    // =========================================================

    private UserResponseDTO buildUserResponse(
            User user,
            Organization organization) {

        UserResponseDTO response =
                new UserResponseDTO();

        response.setId(user.getId());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());

        if (user.getRole() != null) {
            response.setRole(
                    user.getRole()
                            .getName()
                            .name());
        }

        if (organization != null) {
            response.setOrganizationId(
                    organization.getId());

            response.setOrganizationName(
                    organization.getName());

            response.setOrganizationSlug(
                    organization.getSlug());
        }

        return response;
    }

    // =========================================================
    // NORMALIZATION
    // =========================================================

    private String normalizeEmail(String email) {

        if (email == null) {
            return null;
        }

        return email.trim().toLowerCase();
    }

    private String normalizePhone(String phone) {

        if (phone == null) {
            return null;
        }

        return phone.trim();
    }

    private String normalizeOrganizationName(
            String organizationName) {

        return organizationName
                .trim()
                .replaceAll("\\s+", " ");
    }

    // =========================================================
    // UNIQUE ORGANIZATION SLUG
    // =========================================================

    private String generateUniqueSlug(
            String organizationName) {

        String baseSlug =
                organizationName
                        .toLowerCase()
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("^-+", "")
                        .replaceAll("-+$", "");

        if (baseSlug.isEmpty()) {
            baseSlug = "organization";
        }

        /*
         * Keep the slug within the database column limit.
         */
        if (baseSlug.length() > 85) {
            baseSlug =
                    baseSlug.substring(0, 85)
                            .replaceAll("-+$", "");
        }

        String slug =
                baseSlug + "-" + randomSlugSuffix();

        while (organizationRepository.existsBySlug(slug)) {

            slug =
                    baseSlug + "-" + randomSlugSuffix();
        }

        return slug;
    }

    private String randomSlugSuffix() {

        return UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);
    }
}
