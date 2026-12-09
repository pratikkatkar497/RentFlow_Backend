
package com.RentFlow.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.Organization;

public interface PlatformAnalyticsRepository
        extends Repository<Organization, Long> {

    @Query(
        value = "SELECT COALESCE(SUM(amount), 0) "
              + "FROM payment_orders "
              + "WHERE status = 'PAID' AND currency = 'INR'",
        nativeQuery = true
    )
    BigDecimal findTotalPaidSubscriptionRevenue();

    @Query(
        value = "SELECT COALESCE(SUM(amount), 0) "
              + "FROM payment_orders "
              + "WHERE status = 'PAID' "
              + "AND currency = 'INR' "
              + "AND paid_at >= :startDate "
              + "AND paid_at < :endDate",
        nativeQuery = true
    )
    BigDecimal findPaidSubscriptionRevenueBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Query(
        value = "SELECT DATE_FORMAT(paid_at, '%Y-%m') AS month_key, "
              + "COALESCE(SUM(amount), 0) AS total_amount, "
              + "COUNT(*) AS transaction_count "
              + "FROM payment_orders "
              + "WHERE status = 'PAID' "
              + "AND currency = 'INR' "
              + "AND paid_at >= :startDate "
              + "AND paid_at < :endDate "
              + "GROUP BY DATE_FORMAT(paid_at, '%Y-%m') "
              + "ORDER BY month_key",
        nativeQuery = true
    )
    List<Object[]> findMonthlyPaidSubscriptionRevenue(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Query(
        value = "SELECT DATE_FORMAT(created_at, '%Y-%m') AS month_key, "
              + "COUNT(*) AS organization_count "
              + "FROM organizations "
              + "WHERE created_at >= :startDate "
              + "AND created_at < :endDate "
              + "GROUP BY DATE_FORMAT(created_at, '%Y-%m') "
              + "ORDER BY month_key",
        nativeQuery = true
    )
    List<Object[]> findMonthlyOrganizationGrowth(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    @Query(
        value = "SELECT COUNT(DISTINCT unit_id) "
              + "FROM unit_ownership "
              + "WHERE status = 'ACTIVE'",
        nativeQuery = true
    )
    long countDistinctActivelyManagedUnits();

    @Query(
        value = "SELECT COUNT(*) "
              + "FROM organizations "
              + "WHERE created_at >= :startDate "
              + "AND created_at < :endDate",
        nativeQuery = true
    )
    long countOrganizationsCreatedBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}
