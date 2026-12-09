package com.RentFlow.service;

import com.RentFlow.dto.response.PageResponseDTO;
import com.RentFlow.dto.response.SubscriptionPurchaseHistoryDTO;
import com.RentFlow.enums.PaymentOrderStatus;

public interface AdminSubscriptionPurchaseService {

    PageResponseDTO<SubscriptionPurchaseHistoryDTO>
            getSubscriptionPurchaseHistory(
                    int page,
                    int size,
                    PaymentOrderStatus status,
                    String search,
                    Long organizationId);
}