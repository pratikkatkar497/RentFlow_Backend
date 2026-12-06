package com.RentFlow.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Subscription;
import com.RentFlow.enums.SubscriptionStatus;

public interface SubscriptionRepository
        extends JpaRepository<Subscription, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Subscription>
            findByOrganizationIdAndStatus(
                    Long organizationId,
                    SubscriptionStatus status);

    Optional<Subscription>
            findByOrganization(
                    Organization organization);

    Optional<Subscription>
            findByOrganizationId(
                    Long organizationId);
    List<Subscription> findByCreatedAtBetween(
            LocalDateTime start,
            LocalDateTime end);
    
    List<Subscription> findByStatusAndEndDateLessThanEqual(
            SubscriptionStatus status,
            LocalDateTime endDate
    );
    List<Subscription> findByStatusAndEndDateBetween(
            SubscriptionStatus status,
            LocalDateTime startDate,
            LocalDateTime endDate
    );
    

boolean existsByPlanId(Long planId);

boolean existsByPlan_Id(Long planId);


    List<Subscription>
            findAllByOrderByIdDesc();

    List<Subscription>
            findByStatusOrderByIdDesc(
                    SubscriptionStatus status);

    long countByStatus(
            SubscriptionStatus status);

    boolean existsByOrganizationId(
            Long organizationId);
}