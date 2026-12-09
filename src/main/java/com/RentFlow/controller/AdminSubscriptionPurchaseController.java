package com.RentFlow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.response.PageResponseDTO;
import com.RentFlow.dto.response.SubscriptionPurchaseHistoryDTO;
import com.RentFlow.enums.PaymentOrderStatus;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.AdminSubscriptionPurchaseService;

@RestController
@RequestMapping("/api/admin/subscription-purchases")
public class AdminSubscriptionPurchaseController {

    private final AdminSubscriptionPurchaseService purchaseService;

    public AdminSubscriptionPurchaseController(
            AdminSubscriptionPurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<
            PageResponseDTO<SubscriptionPurchaseHistoryDTO>>>
            getSubscriptionPurchaseHistory(
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "10") int size,
                    @RequestParam(required = false) PaymentOrderStatus status,
                    @RequestParam(required = false) String search,
                    @RequestParam(required = false) Long organizationId) {

        PageResponseDTO<SubscriptionPurchaseHistoryDTO> result =
                purchaseService.getSubscriptionPurchaseHistory(
                        page,
                        size,
                        status,
                        search,
                        organizationId);

        ApiResponse<PageResponseDTO<SubscriptionPurchaseHistoryDTO>>
                response = new ApiResponse<>(
                        true,
                        "Subscription purchase history fetched successfully",
                        result);

        return ResponseEntity.ok(response);
    }
}