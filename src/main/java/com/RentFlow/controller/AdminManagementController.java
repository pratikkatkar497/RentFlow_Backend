
package com.RentFlow.controller;

import java.util.List;

import javax.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.request.CreateAdminRequestDTO;
import com.RentFlow.dto.response.AdminUserResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.AdminUserService;

@RestController
@RequestMapping("/api/admin/admins")
public class AdminManagementController {

    private final AdminUserService adminUserService;

    public AdminManagementController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AdminUserResponseDTO>> createAdmin(
            @Valid @RequestBody CreateAdminRequestDTO request) {

        AdminUserResponseDTO admin =
                adminUserService.createAdmin(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "Admin created successfully.",
                        admin));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AdminUserResponseDTO>>> getAllAdmins() {

        List<AdminUserResponseDTO> admins =
                adminUserService.getAllAdmins();

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Admins retrieved successfully.",
                        admins));
    }
    
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<AdminUserResponseDTO>> updateAdminStatus(
            @PathVariable Long id,
            @RequestParam boolean enabled) {

        AdminUserResponseDTO admin =
                adminUserService.updateAdminStatus(id, enabled);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Admin status updated successfully.",
                        admin));
    }
}
