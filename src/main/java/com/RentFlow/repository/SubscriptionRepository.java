package com.RentFlow.repository;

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