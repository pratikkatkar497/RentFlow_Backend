package com.RentFlow.service.Impl;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.PropertyFilterRequestDTO;
import com.RentFlow.dto.request.PropertyRequestDTO;
import com.RentFlow.dto.response.PropertyResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.PropertyAccess;
import com.RentFlow.entity.User;
import com.RentFlow.enums.PropertyAccessStatus;
import com.RentFlow.enums.PropertyStatus;
import com.RentFlow.enums.RoleType;
import com.RentFlow.exception.AccessDeniedException;
import com.RentFlow.exception.BadRequestException;
import com.RentFlow.exception.DuplicateResourceException;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.PropertyAccessRepository;
import com.RentFlow.repository.PropertyRepository;
import com.RentFlow.repository.TenantRepository;
import com.RentFlow.repository.UnitRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.repository.projection.PropertyUnitSummaryProjection;
import com.RentFlow.service.PropertyService;
import com.RentFlow.service.SubscriptionAccessScope;
import com.RentFlow.service.SubscriptionLimitService;
import com.RentFlow.specification.PropertySpecification;
import com.RentFlow.util.PropertyAddressNormalizer;

@Service
public class PropertyServiceImpl
        implements PropertyService {

    private final PropertyRepository propertyRepository;
    private final PropertyAccessRepository propertyAccessRepository;
    private final UserRepository userRepository;
    private final SubscriptionLimitService subscriptionLimitService;
    private final ModelMapper modelMapper;
    private final TenantRepository tenantRepository;
    private final UnitRepository unitRepository;
    private final SubscriptionAccessScopeService subscriptionAccessScopeService;

    public PropertyServiceImpl(
            PropertyRepository propertyRepository,
            PropertyAccessRepository propertyAccessRepository,
            TenantRepository tenantRepository,
            UnitRepository unitRepository,
            UserRepository userRepository,
            SubscriptionLimitService subscriptionLimitService,
            SubscriptionAccessScopeService subscriptionAccessScopeService,
            ModelMapper modelMapper) {

        this.propertyRepository = propertyRepository;
        this.propertyAccessRepository = propertyAccessRepository;
        this.tenantRepository = tenantRepository;
        this.unitRepository = unitRepository;
        this.userRepository = userRepository;
        this.subscriptionLimitService = subscriptionLimitService;
        this.subscriptionAccessScopeService = subscriptionAccessScopeService;
        this.modelMapper = modelMapper;
    }

    // =========================================================
    // CURRENT USER
    // =========================================================

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "User is not authenticated");
        }

        String email =
                authentication.getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found"));
    }

    // =========================================================
    // CURRENT ORGANIZATION
    // =========================================================

  
    private Organization getCurrentOrganization(
            User user) {

        if (user == null) {

            throw new AccessDeniedException(
                    "User is not available");
        }

        Organization organization =
                user.getOrganization();

        requireActiveOrganization(
                organization);

        return organization;
    }
   


    private void requireActiveOrganization(
            Organization organization) {

        if (organization == null) {

            throw new AccessDeniedException(
                    "User is not associated with an organization");
        }

        if (organization.getStatus() == null) {

            throw new AccessDeniedException(
                    "Organization status is not configured");
        }

        if (organization.getStatus()
                != com.RentFlow.enums.OrganizationStatus.ACTIVE) {

            throw new AccessDeniedException(
                    "Organization is not active");
        }
    }
   

    // =========================================================
    // ROLE
    // =========================================================

    private RoleType getRole(User user) {

        if (user.getRole() == null ||
                user.getRole().getName() == null) {

            throw new AccessDeniedException(
                    "User role is not configured");
        }

        return user.getRole().getName();
    }

    // =========================================================
    // OWNER CHECK
    // =========================================================

    private void requireOwner(User user) {

        if (getRole(user) != RoleType.OWNER) {

            throw new AccessDeniedException(
                    "Only organization owners can perform this action");
        }
    }

    // =========================================================
    // NORMALIZE VALUE
    // =========================================================

    private String normalizeValue(
            String value) {

        if (value == null) {
            return "";
        }

        return value
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase();
    }

    // =========================================================
    // PHYSICAL IDENTITY
    // =========================================================


private String buildPhysicalIdentityKey(Property property) {
    return PropertyAddressNormalizer.buildKey(
            property.getAddressLine1(),
            property.getAddressLine2(),
            property.getCity(),
            property.getState(),
            property.getCountry(),
            property.getPostalCode()
    );
}

    // =========================================================
    // PROPERTY ACCESS
    // =========================================================

    private boolean hasPropertyAccess(
            Property property,
            User user,
            Organization organization) {

        return propertyAccessRepository
                .existsByPropertyAndOrganizationAndStatus(
                        property,
                        organization,
                        PropertyAccessStatus.ACTIVE)
                &&
                propertyAccessRepository
                        .existsByPropertyAndUserAndStatus(
                                property,
                                user,
                                PropertyAccessStatus.ACTIVE);
    }

    // =========================================================
    // AUTHORIZE PROPERTY
    // =========================================================
    private Property getAuthorizedProperty(
            Long propertyId,
            User user) {

        Organization organization =
                getCurrentOrganization(user);

        Long organizationId = organization.getId();

        RoleType role = getRole(user);

        Property property;

        if (role == RoleType.OWNER) {

            property = propertyRepository
                    .findPropertyAccessibleToOwner(
                            propertyId,
                            organizationId,
                            user.getId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Property not found"));

        } else if (role == RoleType.MANAGER) {

            property = propertyRepository
                    .findAccessibleProperty(
                            propertyId,
                            organizationId,
                            user.getId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Property not found"));

        } else {

            throw new AccessDeniedException(
                    "You do not have permission to access properties");
        }

        validatePropertySubscriptionAccess(
                property,
                organizationId);

        return property;
    }
    
    
    
    private void validatePropertySubscriptionAccess(
            Property property,
            Long organizationId) {

        SubscriptionAccessScope scope =
                subscriptionAccessScopeService.getAccessScope(
                        organizationId);

        if (scope.isRestricted()
                && !scope.allowsProperty(property.getId())) {

            throw new ResourceNotFoundException(
                    "Property not found");
        }
    }

    // =========================================================
    // CREATE
    // =========================================================


    @Override
    @Transactional
    public PropertyResponseDTO createProperty(
            PropertyRequestDTO request) {

        // =========================================================
        // 1. CURRENT USER
        // =========================================================

        User currentUser =
                getCurrentUser();

        // =========================================================
        // 2. ONLY OWNER CAN CREATE PROPERTY
        //
        // For the current MVP:
        //
        // OWNER   -> can create
        // MANAGER -> cannot create
        // TENANT  -> cannot create
        //
        // We can introduce manager-created draft properties later
        // as a separate business workflow.
        // =========================================================

        requireOwner(currentUser);

        // =========================================================
        // 3. CURRENT ORGANIZATION
        // =========================================================

        Organization organization =
                getCurrentOrganization(
                        currentUser);

        Long organizationId =
                organization.getId();

        // =========================================================
        // 4. SUBSCRIPTION VALIDATION
        // =========================================================

        subscriptionLimitService
                .checkSubscriptionActive(
                        organizationId);

        subscriptionLimitService
                .checkPropertyLimit(
                        organizationId);

        // =========================================================
        // 5. MAP REQUEST → PROPERTY
        //
        // Organization, owner, status and physical identity are
        // NEVER accepted from the frontend.
        // =========================================================

        Property property =
                modelMapper.map(
                        request,
                        Property.class);

        // =========================================================
        // 6. SERVER-CONTROLLED FIELDS
        // =========================================================

        property.setOrganization(
                organization);

        /*
         * Temporary compatibility field.
         *
         * Other modules still use property.owner.
         * It will be removed after those modules are migrated.
         */
        property.setOwner(
                currentUser);

        /*
         * New properties always start as AVAILABLE.
         *
         * The client cannot decide the initial status.
         */
        property.setStatus(
                PropertyStatus.AVAILABLE);

        // =========================================================
        // 7. BUILD PHYSICAL IDENTITY
        //
        // Property name is intentionally not included.
        //
        // Renaming:
        //
        // "Pratik Properties"
        // →
        // "Pratik Heights"
        //
        // must not make the same physical property look like a
        // completely different property.
        // =========================================================


String physicalIdentityKey =
        buildPhysicalIdentityKey(property);

if (physicalIdentityKey.length() > 500) {
    throw new BadRequestException(
            "Property address is too long");
}

// Compare against existing address fields, not legacy stored keys.
List<Property> existingProperties =
        propertyRepository.findAll();

for (Property existingProperty : existingProperties) {

    String existingKey =
            buildPhysicalIdentityKey(existingProperty);

    if (physicalIdentityKey.equals(existingKey)) {

        Long existingOrganizationId =
                existingProperty.getOrganization() != null
                        ? existingProperty.getOrganization().getId()
                        : null;

        if (organizationId.equals(existingOrganizationId)) {
            throw new DuplicateResourceException(
                    "A property with the same physical address "
                    + "already exists in your organization.");
        }

        throw new DuplicateResourceException(
                "This physical property is already registered "
                + "by another organization. Request access "
                + "instead of creating a duplicate.");
    }
}

property.setPhysicalIdentityKey(physicalIdentityKey);

     // =========================================================
     // 8. APPLICATION-LEVEL DUPLICATE CHECK
     // =========================================================

     // First, check duplicates inside the current organization.
     if (propertyRepository
             .existsByOrganizationIdAndPhysicalIdentityKey(
                     organizationId,
                     physicalIdentityKey)) {

         throw new DuplicateResourceException(
                 "A property with the same physical address "
                 + "already exists in your organization");
     }

     // Next, check for a matching physical property
     // registered by another organization.
     List<Property> matchingProperties =
             propertyRepository.findByPhysicalIdentityKey(
                     physicalIdentityKey);

     boolean existsInAnotherOrganization =
             matchingProperties.stream()
                     .anyMatch(existingProperty ->
                             existingProperty.getOrganization() != null
                             && !organizationId.equals(
                                     existingProperty
                                             .getOrganization()
                                             .getId()));

     if (existsInAnotherOrganization) {
         throw new DuplicateResourceException(
                 "A property with this physical address may "
                 + "already be registered by another organization. "
                 + "Please review the matching property and request "
                 + "access instead of creating a duplicate.");
     }

     // Continue with the existing code.
     property.setPhysicalIdentityKey(
             physicalIdentityKey);
     
     
        // =========================================================
        // 9. SAVE PROPERTY
        // =========================================================

        Property savedProperty;

        try {

            /*
             * saveAndFlush() is intentional here.
             *
             * It makes the database constraint execute while this
             * transaction is still inside the create operation.
             *
             * The database UNIQUE constraint is the final protection
             * against two concurrent requests creating the same
             * physical property.
             */
            savedProperty =
                    propertyRepository.saveAndFlush(
                            property);

        } catch (org.springframework.dao.DataIntegrityViolationException ex) {

            /*
             * Application-level duplicate checking is not enough
             * under concurrency.
             *
             * Database constraint:
             *
             * UNIQUE(
             *     organization_id,
             *     physical_identity_key
             * )
             *
             * is the final protection.
             */

            throw new DuplicateResourceException(
                    "A property with the same physical address "
                    + "already exists in your organization");
        }

        // =========================================================
        // 10. CREATE OWNER PROPERTY ACCESS
        //
        // Every newly-created property gets an OWNER access record.
        //
        // This keeps PropertyAccess consistent from the beginning.
        // =========================================================

        PropertyAccess ownerAccess =
                new PropertyAccess();

        ownerAccess.setProperty(
                savedProperty);

        ownerAccess.setOrganization(
                organization);

        ownerAccess.setUser(
                currentUser);

        ownerAccess.setAccessType(
                com.RentFlow.enums.PropertyAccessType.OWNER);

        ownerAccess.setStatus(
                PropertyAccessStatus.ACTIVE);

        ownerAccess.setGrantedAt(
                java.time.LocalDateTime.now());

        ownerAccess.setRevokedAt(
                null);

        // =========================================================
        // 11. SAVE OWNER ACCESS
        // =========================================================

        try {

            propertyAccessRepository.saveAndFlush(
                    ownerAccess);

        } catch (org.springframework.dao.DataIntegrityViolationException ex) {

            /*
             * Because the entire method is transactional, an error
             * here causes the Property creation to roll back too.
             *
             * We never want:
             *
             * Property exists
             * BUT
             * Owner access does not exist
             */

            throw new DuplicateResourceException(
                    "Property access could not be created");
        }

        // =========================================================
        // 12. RETURN RESPONSE
        // =========================================================

        return convertToResponse(
                savedProperty);
    }
    
    // =========================================================
    // GET BY ID
    // =========================================================

    @Override
    @Transactional
    public PropertyResponseDTO getPropertyById(
            Long id) {

        User currentUser =
                getCurrentUser();

        Property property =
                getAuthorizedProperty(
                        id,
                        currentUser);

        return convertToResponse(
                property);
    }

    // =========================================================
    // GET MY PROPERTIES
    // =========================================================

    @Override
    @Transactional
    public Page<PropertyResponseDTO> getMyProperties(
            Pageable pageable) {

        User currentUser =
                getCurrentUser();

        Organization organization =
                getCurrentOrganization(
                        currentUser);

        Long organizationId =
                organization.getId();

        RoleType role =
                getRole(currentUser);

        Page<Property> properties;

        if (role == RoleType.OWNER) {

            properties =
                    propertyRepository
                            .findPropertiesAccessibleToOwner(
                                    organizationId,
                                    currentUser.getId(),
                                    pageable);
        } else if (role == RoleType.MANAGER) {

            properties =
                    propertyRepository
                            .findAccessibleProperties(
                                    organizationId,
                                    currentUser.getId(),
                                    pageable);

        } else {

            throw new AccessDeniedException(
                    "You do not have permission to access properties");
        }
        
        SubscriptionAccessScope scope =
                subscriptionAccessScopeService.getAccessScope(
                        organizationId);

        if (scope.isRestricted()) {

            properties = getRestrictedPropertyPage(
                    currentUser,
                    pageable,
                    scope);
        }

        return convertPageWithSummary(
                properties);
    }

    
    
    
    
    private Page<Property> getRestrictedPropertyPage(
            User currentUser,
            Pageable pageable,
            SubscriptionAccessScope scope) {

        if (!scope.hasAccessibleResources()
                && scope.getPropertyId() == null) {

            return new PageImpl<>(
                    Collections.emptyList(),
                    pageable,
                    0);
        }

        if (scope.getPropertyId() == null) {

            return new PageImpl<>(
                    Collections.emptyList(),
                    pageable,
                    0);
        }

        // Only the first page can contain the one permitted property.
        if (pageable.getOffset() > 0) {

            return new PageImpl<>(
                    Collections.emptyList(),
                    pageable,
                    1);
        }

        Property property = getAuthorizedProperty(
                scope.getPropertyId(),
                currentUser);

        return new PageImpl<>(
                Collections.singletonList(property),
                pageable,
                1);
    }
    
    
    // =========================================================
    // UPDATE
    // =========================================================

   
    @Transactional
    @Override
    public PropertyResponseDTO updateProperty(
            Long id,
            PropertyRequestDTO request) {

        // =========================================================
        // 1. CURRENT USER
        // =========================================================

        User currentUser =
                getCurrentUser();

        // =========================================================
        // 2. ONLY OWNER CAN UPDATE PROPERTY MASTER DATA
        //
        // Manager access allows property usage/management, but does
        // not transfer ownership or give permission to modify the
        // organization's property master record.
        // =========================================================

        requireOwner(currentUser);

        // =========================================================
        // 3. GET PROPERTY ONLY FROM CURRENT ORGANIZATION
        //
        // This also prevents IDOR / cross-organization updates.
        // =========================================================

        Property property =
                getAuthorizedProperty(
                        id,
                        currentUser);

        // =========================================================
        // 4. UPDATE CLIENT-MANAGEABLE FIELDS ONLY
        //
        // We intentionally DO NOT update:
        //
        // organization
        // owner
        // physicalIdentityKey
        // status
        // createdAt
        // updatedAt
        //
        // These are server-controlled fields.
        // =========================================================

        property.setPropertyName(
                request.getPropertyName());

        property.setDescription(
                request.getDescription());

        property.setPropertyType(
                request.getPropertyType());

        property.setAddressLine1(
                request.getAddressLine1());

        property.setAddressLine2(
                request.getAddressLine2());

        property.setCity(
                request.getCity());

        property.setState(
                request.getState());

        property.setCountry(
                request.getCountry());

        property.setPostalCode(
                request.getPostalCode());

        // =========================================================
        // 5. REBUILD PHYSICAL IDENTITY
        //
        // If the address changes, the identity key changes.
        //
        // Example:
        //
        // Old:
        // Pune|Maharashtra|411001
        //
        // New:
        // Pune|Maharashtra|411057
        //
        // This is treated as a different physical identity.
        // =========================================================

        String physicalIdentityKey =
                buildPhysicalIdentityKey(
                        property);

        if (physicalIdentityKey.length() > 500) {

            throw new BadRequestException(
                    "Property address is too long");
        }


        // =========================================================
        // 6. CHECK DUPLICATE PHYSICAL PROPERTY
        // Search across all organizations.
        // Exclude the property currently being updated.
        // =========================================================

        Long organizationId =
                getCurrentOrganization(currentUser).getId();

        List<Property> matchingProperties =
                propertyRepository.findByPhysicalIdentityKey(
                        physicalIdentityKey);

        for (Property existingProperty : matchingProperties) {

            // Allow updating the same property.
            if (existingProperty.getId().equals(property.getId())) {
                continue;
            }

            Organization existingOrganization =
                    existingProperty.getOrganization();

            if (existingOrganization == null) {
                continue;
            }

            Long existingOrganizationId =
                    existingOrganization.getId();

            if (organizationId.equals(existingOrganizationId)) {
                throw new DuplicateResourceException(
                        "A property with the same physical address "
                        + "already exists in your organization");
            }

            throw new DuplicateResourceException(
                    "A property with this physical address may "
                    + "already be registered by another organization. "
                    + "Please review the matching property and request "
                    + "access instead of creating a duplicate.");
        }



     // 7. SERVER-CONTROLLED PHYSICAL IDENTITY

        property.setPhysicalIdentityKey(physicalIdentityKey);

        // =========================================================
        // 8. SAVE
        //
        // The database UNIQUE constraint remains the final
        // concurrency protection:
        //
        // organization_id + physical_identity_key
        // =========================================================

        try {

            Property updatedProperty =
                    propertyRepository.saveAndFlush(
                            property);

            return convertToResponse(
                    updatedProperty);

        } catch (
                org.springframework.dao.DataIntegrityViolationException ex) {

            throw new DuplicateResourceException(
                    "A property with the same physical address "
                    + "already exists in your organization");
        }
    }
    

    // =========================================================
    // DELETE
    // =========================================================

  
    @Transactional
    @Override
    public void deleteProperty(
            Long id) {

        // =========================================================
        // 1. CURRENT USER
        // =========================================================

        User currentUser =
                getCurrentUser();

        // =========================================================
        // 2. ONLY OWNER CAN DELETE
        // =========================================================

        requireOwner(currentUser);

        // =========================================================
        // 3. ORGANIZATION-SCOPED PROPERTY LOOKUP
        //
        // This prevents an owner from deleting a property belonging
        // to another organization.
        // =========================================================

        Organization organization =
                getCurrentOrganization(currentUser);
        
        

        Property property =
                propertyRepository
                        .findByIdAndOrganizationId(
                                id,
                                organization.getId())
                        .orElseThrow(() ->
                                new AccessDeniedException(
                                        "Only the original owning organization "
                                        + "can delete this property"));
        validatePropertySubscriptionAccess(
                property,
                organization.getId());
        // =========================================================
        // 4. DO NOT DELETE PROPERTY WITH TENANT HISTORY
        //
        // A property that has tenant/business history should not be
        // physically removed from the database.
        // =========================================================

        if (tenantRepository
                .existsByProperty(property)) {

            throw new BadRequestException(
                    "Property cannot be deleted because "
                    + "it has tenant history. "
                    + "Deactivate or archive the property instead.");
        }

        // =========================================================
        // 5. DO NOT DELETE PROPERTY WITH UNITS
        //
        // Units are business records belonging to the property.
        // Removing the property would either:
        //
        // - break the relationship
        // - cascade-delete business data
        // - or fail because of FK constraints
        //
        // None of those is acceptable.
        // =========================================================

        if (unitRepository
                .countByProperty(property) > 0) {

            throw new BadRequestException(
                    "Property cannot be deleted because "
                    + "it has associated units. "
                    + "Remove or archive the units first.");
        }

        // =========================================================
        // 6. REMOVE PROPERTY ACCESS RECORDS FIRST
        //
        // property_access.property_id is a foreign key to Property.
        //
        // Therefore the access records must be removed before the
        // Property itself.
        // =========================================================

        propertyAccessRepository
                .deleteByProperty(property);

        // =========================================================
        // 7. DELETE PROPERTY
        //
        // At this point:
        //
        // - no tenants
        // - no units
        // - access records removed
        //
        // Therefore this is a controlled physical deletion.
        // =========================================================

        propertyRepository.delete(property);
    }
    
    // =========================================================
    // FILTER
    // =========================================================

    @Override
    @Transactional
    public Page<PropertyResponseDTO> filterProperties(
            PropertyFilterRequestDTO request,
            Pageable pageable) {

        User currentUser =
                getCurrentUser();

        Organization organization =
                getCurrentOrganization(
                        currentUser);

        RoleType role =
                getRole(currentUser);

        boolean owner =
                role == RoleType.OWNER;

        if (!owner &&
                role != RoleType.MANAGER) {

            throw new AccessDeniedException(
                    "You do not have permission to access properties");
        }

        Page<Property> properties =
                propertyRepository.findAll(
                		PropertySpecification
                        .filterProperties(
                                organization.getId(),
                                currentUser.getId(),
                                owner,
                                request.getSearch(),
                                request.getCity(),
                                request.getState(),
                                request.getCountry(),
                                request.getPostalCode(),
                                request.getAddressLine1(),
                                request.getAddressLine2(),
                                request.getPropertyType(),
                                request.getStatus()),
                        pageable);
        SubscriptionAccessScope scope =
                subscriptionAccessScopeService.getAccessScope(
                        organization.getId());

        if (scope.isRestricted()) {

            properties = getRestrictedPropertyPage(
                    currentUser,
                    pageable,
                    scope);
        }
        return convertPageWithSummary(
                properties);
    }

    // =========================================================
    // PAGE + SUMMARY
    // =========================================================

    private Page<PropertyResponseDTO>
            convertPageWithSummary(
                    Page<Property> properties) {

        List<Long> propertyIds =
                properties.getContent()
                        .stream()
                        .map(Property::getId)
                        .collect(Collectors.toList());

        Map<Long, PropertyUnitSummaryProjection>
                summaryMap =
                getUnitSummaryMap(
                        propertyIds);

        return properties.map(property -> {

            PropertyResponseDTO response =
                    convertToResponseWithoutSummary(
                            property);

            PropertyUnitSummaryProjection summary =
                    summaryMap.get(
                            property.getId());

            applyUnitSummary(
                    response,
                    summary);

            return response;
        });
    }

    // =========================================================
    // ENTITY -> RESPONSE
    // =========================================================

    private PropertyResponseDTO convertToResponse(
            Property property) {

        PropertyResponseDTO response =
                convertToResponseWithoutSummary(
                        property);

        Map<Long, PropertyUnitSummaryProjection>
                summaryMap =
                getUnitSummaryMap(
                        List.of(property.getId()));

        applyUnitSummary(
                response,
                summaryMap.get(
                        property.getId()));

        return response;
    }

    // =========================================================
    // UNIT SUMMARY
    // =========================================================

    private Map<Long, PropertyUnitSummaryProjection>
            getUnitSummaryMap(
                    List<Long> propertyIds) {

        Map<Long, PropertyUnitSummaryProjection>
                summaryMap =
                new HashMap<>();

        if (propertyIds == null ||
                propertyIds.isEmpty()) {

            return summaryMap;
        }

        List<PropertyUnitSummaryProjection>
                summaries =
                unitRepository
                        .getPropertyUnitSummaries(
                                propertyIds);

        for (PropertyUnitSummaryProjection summary
                : summaries) {

            summaryMap.put(
                    summary.getPropertyId(),
                    summary);
        }

        return summaryMap;
    }

    // =========================================================
    // APPLY SUMMARY
    // =========================================================

    private void applyUnitSummary(
            PropertyResponseDTO response,
            PropertyUnitSummaryProjection summary) {

        if (summary == null) {

            response.setTotalUnits(0L);
            response.setAvailableUnits(0L);
            response.setOccupiedUnits(0L);
            response.setMaintenanceUnits(0L);
            response.setInactiveUnits(0L);

            response.setMinRent(null);
            response.setMaxRent(null);

            response.setMinArea(null);
            response.setMaxArea(null);

            response.setMinBedrooms(null);
            response.setMaxBedrooms(null);

            return;
        }

        response.setTotalUnits(
                summary.getTotalUnits());

        response.setAvailableUnits(
                summary.getAvailableUnits());

        response.setOccupiedUnits(
                summary.getOccupiedUnits());

        response.setMaintenanceUnits(
                summary.getMaintenanceUnits());

        response.setInactiveUnits(
                summary.getInactiveUnits());

        response.setMinRent(
                summary.getMinRent());

        response.setMaxRent(
                summary.getMaxRent());

        response.setMinArea(
                summary.getMinArea());

        response.setMaxArea(
                summary.getMaxArea());

        response.setMinBedrooms(
                summary.getMinBedrooms());

        response.setMaxBedrooms(
                summary.getMaxBedrooms());
    }

    // =========================================================
    // RESPONSE WITHOUT SUMMARY
    // =========================================================

    private PropertyResponseDTO convertToResponseWithoutSummary(
            Property property) {

        PropertyResponseDTO response =
                modelMapper.map(
                        property,
                        PropertyResponseDTO.class);

        User currentUser = getCurrentUser();

        Organization currentOrganization =
                getCurrentOrganization(currentUser);

        boolean isOriginalOrganization =
                property.getOrganization() != null
                && currentOrganization.getId().equals(
                        property.getOrganization().getId());

        response.setCanManagePropertyMaster(
                isOriginalOrganization
                && getRole(currentUser) == RoleType.OWNER);

        return response;
    }
}