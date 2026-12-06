
package com.RentFlow.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.response.PropertyAccessRequestResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.PropertyAccessRequestService;

@RestController
@RequestMapping("/api/property-access-requests")
public class PropertyAccessRequestController {

    private final PropertyAccessRequestService requestService;

    public PropertyAccessRequestController(
            PropertyAccessRequestService requestService) {
        this.requestService = requestService;
    }

    @PostMapping("/properties/{propertyId}")
    public ResponseEntity<ApiResponse<PropertyAccessRequestResponseDTO>>
            requestAccess(
                    @PathVariable Long propertyId,
                    @RequestParam(required = false) String message) {

        PropertyAccessRequestResponseDTO response =
                requestService.requestAccess(propertyId, message);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "Property access request submitted",
                        response));
    }

    @GetMapping("/incoming")
    public ResponseEntity<
            ApiResponse<List<PropertyAccessRequestResponseDTO>>>
            getIncomingRequests() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Incoming property access requests retrieved",
                requestService.getIncomingRequests()));
    }

    @GetMapping("/outgoing")
    public ResponseEntity<
            ApiResponse<List<PropertyAccessRequestResponseDTO>>>
            getMyRequests() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Your property access requests retrieved",
                requestService.getMyRequests()));
    }

    @GetMapping("/properties/{propertyId}/pending")
    public ResponseEntity<
            ApiResponse<List<PropertyAccessRequestResponseDTO>>>
            getPendingRequests(@PathVariable Long propertyId) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Pending property access requests retrieved",
                requestService.getPendingRequests(propertyId)));
    }

    @PostMapping("/{requestId}/approve")
    public ResponseEntity<ApiResponse<PropertyAccessRequestResponseDTO>>
            approveRequest(
                    @PathVariable Long requestId,
                    @RequestParam(required = false) String note) {

        PropertyAccessRequestResponseDTO response =
                requestService.approveRequest(requestId, note);

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Property access request approved",
                response));
    }

    @PostMapping("/{requestId}/reject")
    public ResponseEntity<ApiResponse<PropertyAccessRequestResponseDTO>>
            rejectRequest(
                    @PathVariable Long requestId,
                    @RequestParam(required = false) String note) {

        PropertyAccessRequestResponseDTO response =
                requestService.rejectRequest(requestId, note);

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Property access request rejected",
                response));
    }

    @DeleteMapping("/{requestId}")
    public ResponseEntity<ApiResponse<Void>> cancelRequest(
            @PathVariable Long requestId) {

        requestService.cancelRequest(requestId);

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Property access request cancelled",
                null));
    }
}
