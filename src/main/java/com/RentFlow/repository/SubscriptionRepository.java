package com.RentFlow.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.RentFlow.dto.response.SubscriptionPlanAnalyticsDTO;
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
    
    @Query(
    	    "SELECT new com.RentFlow.dto.response.SubscriptionPlanAnalyticsDTO(" +
    	    "p.id, " +
    	    "p.name, " +
    	    "COUNT(s.id), " +
    	    "COUNT(DISTINCT o.owner.id), " +
    	    "COUNT(CASE WHEN s.status = com.RentFlow.enums.SubscriptionStatus.ACTIVE THEN s.id END), " +
    	    "COUNT(CASE WHEN s.status = com.RentFlow.enums.SubscriptionStatus.TRIAL THEN s.id END), " +
    	    "COUNT(CASE WHEN s.status = com.RentFlow.enums.SubscriptionStatus.EXPIRED THEN s.id END), " +
    	    "COUNT(CASE WHEN s.status = com.RentFlow.enums.SubscriptionStatus.CANCELLED THEN s.id END)" +
    	    ") " +
    	    "FROM Subscription s " +
    	    "JOIN s.plan p " +
    	    "JOIN s.organization o " +
    	    "GROUP BY p.id, p.name " +
    	    "ORDER BY p.id"
    	)
    	List<SubscriptionPlanAnalyticsDTO> getPlanWiseAnalytics();
    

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