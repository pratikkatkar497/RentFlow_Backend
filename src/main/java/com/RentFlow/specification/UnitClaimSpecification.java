
package com.RentFlow.specification;

import javax.persistence.criteria.Join;
import javax.persistence.criteria.JoinType;
import javax.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import com.RentFlow.entity.Organization;
import com.RentFlow.entity.Property;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitClaim;
import com.RentFlow.entity.User;
import com.RentFlow.enums.UnitClaimStatus;

public final class UnitClaimSpecification {

    private UnitClaimSpecification() {
    }

    // =========================================================
    // ADMIN CLAIM FILTER
    // =========================================================

    public static Specification<UnitClaim> filterClaims(
            UnitClaimStatus status,
            String search) {

        return (root, query, cb) -> {

            Predicate predicate = cb.conjunction();

            // =====================================================
            // STATUS
            // =====================================================

            if (status != null) {

                predicate = cb.and(
                        predicate,
                        cb.equal(
                                root.get("status"),
                                status));
            }

            // =====================================================
            // FREE TEXT SEARCH
            // =====================================================

            if (search != null &&
                    !search.trim().isEmpty()) {

                String pattern =
                        "%"
                        + search.trim().toLowerCase()
                        + "%";

                // -------------------------------------------------
                // Unit
                // -------------------------------------------------

                Join<UnitClaim, Unit> unit =
                        root.join(
                                "unit",
                                JoinType.LEFT);

                // -------------------------------------------------
                // Property
                // -------------------------------------------------

                Join<Unit, Property> property =
                        unit.join(
                                "property",
                                JoinType.LEFT);

                // -------------------------------------------------
                // Requesting Organization
                // -------------------------------------------------

                Join<UnitClaim, Organization>
                        organization =
                        root.join(
                                "requestingOrganization",
                                JoinType.LEFT);

                // -------------------------------------------------
                // Requesting User
                // -------------------------------------------------

                Join<UnitClaim, User> user =
                        root.join(
                                "requestingUser",
                                JoinType.LEFT);

                Predicate searchPredicate =
                        cb.or(

                                // Unit number
                                cb.like(
                                        cb.lower(
                                                unit.get(
                                                        "unitNumber")),
                                        pattern),

                                // Property name
                                cb.like(
                                        cb.lower(
                                                property.get(
                                                        "propertyName")),
                                        pattern),

                                // Property city
                                cb.like(
                                        cb.lower(
                                                property.get(
                                                        "city")),
                                        pattern),

                                // Property state
                                cb.like(
                                        cb.lower(
                                                property.get(
                                                        "state")),
                                        pattern),

                                // Property postal code
                                cb.like(
                                        cb.lower(
                                                property.get(
                                                        "postalCode")),
                                        pattern),

                                // Organization name
                                cb.like(
                                        cb.lower(
                                                organization.get(
                                                        "name")),
                                        pattern),

                                // User first name
                                cb.like(
                                        cb.lower(
                                                user.get(
                                                        "firstName")),
                                        pattern),

                                // User last name
                                cb.like(
                                        cb.lower(
                                                user.get(
                                                        "lastName")),
                                        pattern),

                                // User email
                                cb.like(
                                        cb.lower(
                                                user.get(
                                                        "email")),
                                        pattern),

                                // Request message
                                cb.like(
                                        cb.lower(
                                                root.get(
                                                        "requestMessage")),
                                        pattern),

                                // Review message
                                cb.like(
                                        cb.lower(
                                                root.get(
                                                        "reviewMessage")),
                                        pattern)
                        );

                predicate = cb.and(
                        predicate,
                        searchPredicate);
            }

            // =====================================================
            // SORTING
            // =====================================================

            /*
             * Admin dashboard should show newest claims first.
             *
             * DISTINCT prevents duplicate rows if joins are expanded
             * in the future.
             */
            query.distinct(true);

            query.orderBy(
                    cb.desc(
                            root.get("createdAt")));

            return predicate;
        };
    }
}
