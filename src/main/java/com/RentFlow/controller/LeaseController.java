package com.RentFlow.controller;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.request.CreateLeaseRequestDTO;
import com.RentFlow.dto.request.UpdateLeaseRequestDTO;
import com.RentFlow.dto.response.LeaseResponseDTO;
import com.RentFlow.enums.LeaseStatus;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.LeaseService;

@RestController
@RequestMapping("/api/leases")
public class LeaseController {

    private final LeaseService leaseService;

    /*
     * Only these Lease fields are allowed for sorting.
     *
     * This prevents invalid property names from reaching
     * Spring Data JPA.
     */
    private static final Set<String> ALLOWED_SORT_FIELDS =
            new HashSet<>(
                    Arrays.asList(
                            "id",
                            "monthlyRent",
                            "securityDeposit",
                            "startDate",
                            "endDate",
                            "status"
                    )
            );

    public LeaseController(
            LeaseService leaseService) {

        this.leaseService = leaseService;
    }

    // =========================================================
    // CREATE LEASE
    // =========================================================

    @PostMapping
    public ResponseEntity<ApiResponse<LeaseResponseDTO>> createLease(
            @Valid @RequestBody CreateLeaseRequestDTO request,
            Authentication authentication) {

        LeaseResponseDTO response =
                leaseService.createLease(
                        request,
                        getAuthenticatedEmail(authentication));

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        new ApiResponse<>(
                                true,
                                "Lease created successfully",
                                response));
    }

    // =========================================================
    // TENANT - MY LEASES
    //
    // IMPORTANT:
    // These endpoints are intentionally declared before
    // /{leaseId} so "my" is not interpreted as a Long.
    // =========================================================

    @GetMapping("/my")
    public ResponseEntity<
            ApiResponse<Page<LeaseResponseDTO>>>
            getTenantLeases(

                    @RequestParam(
                            defaultValue = "0")
                    int page,

                    @RequestParam(
                            defaultValue = "10")
                    int size,

                    @RequestParam(
                            defaultValue = "id,desc")
                    String sort,

                    Authentication authentication) {

        Pageable pageable =
                createPageable(
                        page,
                        size,
                        sort);

        Page<LeaseResponseDTO> response =
                leaseService.getTenantLeases(
                        getAuthenticatedEmail(authentication),
                        pageable);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "My leases fetched successfully",
                        response));
    }

    // =========================================================
    // TENANT - MY ACTIVE LEASE
    // =========================================================

    @GetMapping("/my/active")
    public ResponseEntity<
            ApiResponse<LeaseResponseDTO>>
            getMyActiveLease(
                    Authentication authentication) {

        LeaseResponseDTO response =
                leaseService.getMyActiveLease(
                        getAuthenticatedEmail(authentication));

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Active lease fetched successfully",
                        response));
    }

    // =========================================================
    // GET MY LEASES - OWNER
    // =========================================================

    @GetMapping
    public ResponseEntity<
            ApiResponse<Page<LeaseResponseDTO>>>
            getMyLeases(

                    @RequestParam(
                            defaultValue = "0")
                    int page,

                    @RequestParam(
                            defaultValue = "10")
                    int size,

                    @RequestParam(
                            defaultValue = "id,desc")
                    String sort,

                    Authentication authentication) {

        Pageable pageable =
                createPageable(
                        page,
                        size,
                        sort);

        Page<LeaseResponseDTO> response =
                leaseService.getMyLeases(
                        getAuthenticatedEmail(authentication),
                        pageable);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Leases fetched successfully",
                        response));
    }

    // =========================================================
    // GET LEASES BY STATUS
    // =========================================================

    @GetMapping("/status/{status}")
    public ResponseEntity<
            ApiResponse<Page<LeaseResponseDTO>>>
            getLeasesByStatus(

                    @PathVariable
                    LeaseStatus status,

                    @RequestParam(
                            defaultValue = "0")
                    int page,

                    @RequestParam(
                            defaultValue = "10")
                    int size,

                    @RequestParam(
                            defaultValue = "id,desc")
                    String sort,

                    Authentication authentication) {

        Pageable pageable =
                createPageable(
                        page,
                        size,
                        sort);

        Page<LeaseResponseDTO> response =
                leaseService.getMyLeasesByStatus(
                        getAuthenticatedEmail(authentication),
                        status,
                        pageable);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Leases fetched successfully",
                        response));
    }

    // =========================================================
    // FILTER LEASES
    // =========================================================

    @GetMapping("/filter")
    public ResponseEntity<
            ApiResponse<Page<LeaseResponseDTO>>>
            filterLeases(

                    @RequestParam(
                            required = false)
                    String search,

                    @RequestParam(
                            required = false)
                    LeaseStatus status,

                    @RequestParam(
                            required = false)
                    LocalDate startDate,

                    @RequestParam(
                            required = false)
                    LocalDate endDate,

                    @RequestParam(
                            defaultValue = "0")
                    int page,

                    @RequestParam(
                            defaultValue = "10")
                    int size,

                    @RequestParam(
                            defaultValue = "id,desc")
                    String sort,

                    Authentication authentication) {

        Pageable pageable =
                createPageable(
                        page,
                        size,
                        sort);

        Page<LeaseResponseDTO> response =
                leaseService.filterLeases(
                        getAuthenticatedEmail(authentication),
                        search,
                        status,
                        startDate,
                        endDate,
                        pageable);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Leases filtered successfully",
                        response));
    }

    // =========================================================
    // GET LEASE BY ID
    // =========================================================

    @GetMapping("/{leaseId}")
    public ResponseEntity<
            ApiResponse<LeaseResponseDTO>>
            getLeaseById(

                    @PathVariable
                    Long leaseId,

                    Authentication authentication) {

        LeaseResponseDTO response =
                leaseService.getLeaseById(
                        leaseId,
                        getAuthenticatedEmail(authentication));

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Lease fetched successfully",
                        response));
    }

    // =========================================================
    // UPDATE LEASE
    // =========================================================

    @PutMapping("/{leaseId}")
    public ResponseEntity<
            ApiResponse<LeaseResponseDTO>>
            updateLease(

                    @PathVariable
                    Long leaseId,

                    @Valid
                    @RequestBody
                    UpdateLeaseRequestDTO request,

                    Authentication authentication) {

        LeaseResponseDTO response =
                leaseService.updateLease(
                        leaseId,
                        request,
                        getAuthenticatedEmail(authentication));

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Lease updated successfully",
                        response));
    }

    // =========================================================
    // ACTIVATE LEASE
    // =========================================================

    @PostMapping("/{leaseId}/activate")
    public ResponseEntity<
            ApiResponse<LeaseResponseDTO>>
            activateLease(

                    @PathVariable
                    Long leaseId,

                    Authentication authentication) {

        LeaseResponseDTO response =
                leaseService.activateLease(
                        leaseId,
                        getAuthenticatedEmail(authentication));

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Lease activated successfully",
                        response));
    }

    // =========================================================
    // TERMINATE LEASE
    // =========================================================

    @PostMapping("/{leaseId}/terminate")
    public ResponseEntity<
            ApiResponse<LeaseResponseDTO>>
            terminateLease(

                    @PathVariable
                    Long leaseId,

                    Authentication authentication) {

        LeaseResponseDTO response =
                leaseService.terminateLease(
                        leaseId,
                        getAuthenticatedEmail(authentication));

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Lease terminated successfully",
                        response));
    }

    // =========================================================
    // AUTHENTICATED USER
    // =========================================================

    private String getAuthenticatedEmail(
            Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                authentication.getName() == null ||
                authentication.getName()
                        .trim()
                        .isEmpty()) {

            throw new org.springframework.security.access
                    .AccessDeniedException(
                            "User is not authenticated");
        }

        return authentication
                .getName()
                .trim();
    }

    // =========================================================
    // PAGINATION
    // =========================================================

    private Pageable createPageable(
            int page,
            int size,
            String sort) {

        /*
         * Prevent invalid negative page numbers.
         */
        if (page < 0) {
            page = 0;
        }

        /*
         * Default page size.
         */
        if (size < 1) {
            size = 10;
        }

        /*
         * Maximum page size.
         *
         * Prevents clients from requesting extremely
         * large result sets.
         */
        if (size > 100) {
            size = 100;
        }

        Sort sorting =
                parseSort(sort);

        return PageRequest.of(
                page,
                size,
                sorting);
    }

    // =========================================================
    // SORT PARSER
    // =========================================================

    private Sort parseSort(
            String sort) {

        /*
         * Default sorting.
         */
        if (sort == null ||
                sort.trim().isEmpty()) {

            return Sort.by(
                    Sort.Direction.DESC,
                    "id");
        }

        String[] parts =
                sort.split(",");

        String property =
                parts[0].trim();

        /*
         * Invalid/unsupported property:
         *
         * Instead of allowing Spring Data to throw a
         * PropertyReferenceException, fall back to id.
         */
        if (!ALLOWED_SORT_FIELDS
                .contains(property)) {

            property = "id";
        }

        Sort.Direction direction =
                Sort.Direction.DESC;

        if (parts.length > 1 &&
                "asc".equalsIgnoreCase(
                        parts[1].trim())) {

            direction =
                    Sort.Direction.ASC;
        }

        return Sort.by(
                direction,
                property);
    }
}