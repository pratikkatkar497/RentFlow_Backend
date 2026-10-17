
package com.RentFlow.controller;

import java.util.List;

import javax.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.request.CreateUnitRequestDTO;
import com.RentFlow.dto.request.UnitFilterRequestDTO;
import com.RentFlow.dto.request.UpdateUnitRequestDTO;
import com.RentFlow.dto.response.UnitResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.UnitService;

@RestController
@RequestMapping("/api")
public class UnitController {

    private final UnitService unitService;

    public UnitController(
            UnitService unitService) {

        this.unitService = unitService;
    }

    // =========================================================
    // Create Unit
    // =========================================================
    //
    // POST /api/properties/{propertyId}/units
    //
    // The property ID comes from the URL.
    // Service verifies that the property belongs to
    // the authenticated owner.
    //
    // =========================================================

    @PostMapping("/properties/{propertyId}/units")
    public ResponseEntity<ApiResponse<UnitResponseDTO>> createUnit(
            @PathVariable Long propertyId,
            @Valid @RequestBody CreateUnitRequestDTO request) {

        UnitResponseDTO response =
                unitService.createUnit(
                        propertyId,
                        request);

        ApiResponse<UnitResponseDTO> apiResponse =
                new ApiResponse<>(
                        true,
                        "Unit created successfully",
                        response);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(apiResponse);
    }

    // =========================================================
    // Get Units By Property
    // =========================================================
    //
    // GET /api/properties/{propertyId}/units
    //
    // Service verifies property ownership before returning
    // any units.
    //
    // =========================================================

    @GetMapping("/properties/{propertyId}/units")
    public ResponseEntity<
            ApiResponse<List<UnitResponseDTO>>> getUnitsByProperty(
                    @PathVariable Long propertyId) {

        List<UnitResponseDTO> response =
                unitService.getUnitsByProperty(
                        propertyId);

        ApiResponse<List<UnitResponseDTO>> apiResponse =
                new ApiResponse<>(
                        true,
                        "Units fetched successfully",
                        response);

        return ResponseEntity.ok(
                apiResponse);
    }

    // =========================================================
    // Get Unit By ID
    // =========================================================
    //
    // GET /api/units/{unitId}
    //
    // Service verifies ownership through:
    //
    // Unit -> Property -> Owner
    //
    // =========================================================

    @GetMapping("/units/{unitId}")
    public ResponseEntity<ApiResponse<UnitResponseDTO>> getUnitById(
            @PathVariable Long unitId) {

        UnitResponseDTO response =
                unitService.getUnitById(
                        unitId);

        ApiResponse<UnitResponseDTO> apiResponse =
                new ApiResponse<>(
                        true,
                        "Unit fetched successfully",
                        response);

        return ResponseEntity.ok(
                apiResponse);
    }

    // =========================================================
    // Update Unit
    // =========================================================
    //
    // PUT /api/units/{unitId}
    //
    // Unit status is intentionally NOT changed here.
    //
    // =========================================================

    @PutMapping("/units/{unitId}")
    public ResponseEntity<ApiResponse<UnitResponseDTO>> updateUnit(
            @PathVariable Long unitId,
            @Valid @RequestBody UpdateUnitRequestDTO request) {

        UnitResponseDTO response =
                unitService.updateUnit(
                        unitId,
                        request);

        ApiResponse<UnitResponseDTO> apiResponse =
                new ApiResponse<>(
                        true,
                        "Unit updated successfully",
                        response);

        return ResponseEntity.ok(
                apiResponse);
    }
    
    @GetMapping("/units/filter")
    public ResponseEntity<
            ApiResponse<Page<UnitResponseDTO>>> filterUnits(

            @ModelAttribute
            UnitFilterRequestDTO request,

            @PageableDefault(
                    page = 0,
                    size = 10,
                    sort = "id",
                    direction = Sort.Direction.DESC)
            Pageable pageable) {

        Page<UnitResponseDTO> response =
                unitService.filterUnits(
                        request,
                        pageable);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Units fetched successfully",
                        response));
    }
}

