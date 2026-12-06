
package com.RentFlow.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.response.SubscriptionPlanAnalyticsDTO;
import com.RentFlow.repository.SubscriptionRepository;

@Service
public class AdminSubscriptionAnalyticsService {

    private final SubscriptionRepository subscriptionRepository;

    public AdminSubscriptionAnalyticsService(
            SubscriptionRepository subscriptionRepository) {
        this.subscriptionRepository = subscriptionRepository;
    }

    @Transactional(readOnly = true)
    public List<SubscriptionPlanAnalyticsDTO> getPlanWiseAnalytics() {
        return subscriptionRepository.getPlanWiseAnalytics();
    }
}
