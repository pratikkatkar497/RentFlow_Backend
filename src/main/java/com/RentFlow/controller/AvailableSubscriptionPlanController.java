
package com.RentFlow.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.response.SubscriptionPlanResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.SubscriptionPlanService;

@RestController
@RequestMapping("/api/subscription-plans")
public class AvailableSubscriptionPlanController {

    private final SubscriptionPlanService subscriptionPlanService;

    public AvailableSubscriptionPlanController(
            SubscriptionPlanService subscriptionPlanService) {
        this.subscriptionPlanService = subscriptionPlanService;
    }

    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<SubscriptionPlanResponseDTO>>>
            getActivePlans() {

        List<SubscriptionPlanResponseDTO> plans =
                subscriptionPlanService.getAllActivePlans();

        ApiResponse<List<SubscriptionPlanResponseDTO>> response =
                new ApiResponse<>(
                        true,
                        "Active subscription plans retrieved successfully",
                        plans);

        return ResponseEntity.ok(response);
    }
}
