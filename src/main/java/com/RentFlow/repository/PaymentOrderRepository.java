
package com.RentFlow.repository;

import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.dto.response.SubscriptionPurchaseHistoryDTO;
import com.RentFlow.entity.PaymentOrder;
import com.RentFlow.enums.PaymentOrderStatus;

public interface PaymentOrderRepository
        extends JpaRepository<PaymentOrder, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PaymentOrder p "
            + "WHERE p.razorpayOrderId = :orderId")
    Optional<PaymentOrder> findByRazorpayOrderIdForUpdate(
            @Param("orderId") String orderId);

    boolean existsByRazorpayPaymentId(String paymentId);

    boolean existsByPlan_Id(Long id);

    /*
     * Common DTO projection.
     *
     * The purchaser is used when available.
     * Otherwise, the organization owner is used.
     */

    /*
     * GLOBAL PURCHASE HISTORY
     *
     * Returns purchases from all organizations.
     */
    @Query(
        value =
            "SELECT new com.RentFlow.dto.response.SubscriptionPurchaseHistoryDTO("
            + "p.id, "
            + "COALESCE(purchaser.id, owner.id), "
            + "CONCAT("
            + "COALESCE(purchaser.firstName, owner.firstName), "
            + "' ', "
            + "COALESCE(purchaser.lastName, owner.lastName)"
            + "), "
            + "COALESCE(purchaser.email, owner.email), "
            + "org.id, "
            + "org.name, "
            + "plan.id, "
            + "plan.name, "
            + "p.amount, "
            + "p.currency, "
            + "p.status, "
            + "p.razorpayOrderId, "
            + "p.razorpayPaymentId, "
            + "p.createdAt, "
            + "p.paidAt"
            + ") "
            + "FROM PaymentOrder p "
            + "JOIN p.organization org "
            + "JOIN p.plan plan "
            + "LEFT JOIN p.purchaser purchaser "
            + "LEFT JOIN org.owner owner "
            + "WHERE "
            + "(:status IS NULL OR p.status = :status) "
            + "AND ("
            + ":search IS NULL "
            + "OR LOWER(COALESCE(purchaser.firstName, owner.firstName)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(purchaser.lastName, owner.lastName)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(purchaser.email, owner.email)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(org.name) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(plan.name) LIKE LOWER(CONCAT('%', :search, '%'))"
            + ")",
        countQuery =
            "SELECT COUNT(p.id) "
            + "FROM PaymentOrder p "
            + "JOIN p.organization org "
            + "JOIN p.plan plan "
            + "LEFT JOIN p.purchaser purchaser "
            + "LEFT JOIN org.owner owner "
            + "WHERE "
            + "(:status IS NULL OR p.status = :status) "
            + "AND ("
            + ":search IS NULL "
            + "OR LOWER(COALESCE(purchaser.firstName, owner.firstName)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(purchaser.lastName, owner.lastName)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(purchaser.email, owner.email)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(org.name) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(plan.name) LIKE LOWER(CONCAT('%', :search, '%'))"
            + ")"
    )
    Page<SubscriptionPurchaseHistoryDTO> getGlobalSubscriptionPurchaseHistory(
            @Param("status") PaymentOrderStatus status,
            @Param("search") String search,
            Pageable pageable);

    /*
     * ORGANIZATION-SPECIFIC PURCHASE HISTORY
     *
     * Explicitly filters by organization ID.
     * No optional organization condition is used.
     */
    @Query(
        value =
            "SELECT new com.RentFlow.dto.response.SubscriptionPurchaseHistoryDTO("
            + "p.id, "
            + "COALESCE(purchaser.id, owner.id), "
            + "CONCAT("
            + "COALESCE(purchaser.firstName, owner.firstName), "
            + "' ', "
            + "COALESCE(purchaser.lastName, owner.lastName)"
            + "), "
            + "COALESCE(purchaser.email, owner.email), "
            + "org.id, "
            + "org.name, "
            + "plan.id, "
            + "plan.name, "
            + "p.amount, "
            + "p.currency, "
            + "p.status, "
            + "p.razorpayOrderId, "
            + "p.razorpayPaymentId, "
            + "p.createdAt, "
            + "p.paidAt"
            + ") "
            + "FROM PaymentOrder p "
            + "JOIN p.organization org "
            + "JOIN p.plan plan "
            + "LEFT JOIN p.purchaser purchaser "
            + "LEFT JOIN org.owner owner "
            + "WHERE org.id = :organizationId "
            + "AND (:status IS NULL OR p.status = :status) "
            + "AND ("
            + ":search IS NULL "
            + "OR LOWER(COALESCE(purchaser.firstName, owner.firstName)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(purchaser.lastName, owner.lastName)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(purchaser.email, owner.email)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(org.name) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(plan.name) LIKE LOWER(CONCAT('%', :search, '%'))"
            + ")",
        countQuery =
            "SELECT COUNT(p.id) "
            + "FROM PaymentOrder p "
            + "JOIN p.organization org "
            + "JOIN p.plan plan "
            + "LEFT JOIN p.purchaser purchaser "
            + "LEFT JOIN org.owner owner "
            + "WHERE org.id = :organizationId "
            + "AND (:status IS NULL OR p.status = :status) "
            + "AND ("
            + ":search IS NULL "
            + "OR LOWER(COALESCE(purchaser.firstName, owner.firstName)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(purchaser.lastName, owner.lastName)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(COALESCE(purchaser.email, owner.email)) "
            + "LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(org.name) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(plan.name) LIKE LOWER(CONCAT('%', :search, '%'))"
            + ")"
    )
    Page<SubscriptionPurchaseHistoryDTO> getOrganizationSubscriptionPurchaseHistory(
            @Param("organizationId") Long organizationId,
            @Param("status") PaymentOrderStatus status,
            @Param("search") String search,
            Pageable pageable);
}
