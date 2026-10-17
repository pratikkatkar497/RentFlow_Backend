
package com.RentFlow.specification;

import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Subquery;

import org.springframework.data.jpa.domain.Specification;

import com.RentFlow.entity.PropertyAccess;
import com.RentFlow.entity.Unit;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.enums.PropertyAccessStatus;
import com.RentFlow.enums.UnitOwnershipStatus;
import com.RentFlow.enums.UnitStatus;

public final class UnitSpecification {

    private UnitSpecification() {
    }

    public static Specification<Unit> filterUnits(
            Long organizationId,
            Long userId,
            boolean owner,
            String search,
            Long propertyId,
            UnitStatus status,
            java.math.BigDecimal minMonthlyRent,
            java.math.BigDecimal maxMonthlyRent,
            java.math.BigDecimal minArea,
            java.math.BigDecimal maxArea,
            Integer bedrooms,
            Integer floorNumber,
            Boolean parkingAvailable,
            Boolean balconyAvailable) {

        return (root, query, cb) -> {

            Predicate predicate =
                    cb.conjunction();

            // =====================================================
            // ACCESS CONTROL
            //
            // A Unit can be accessed when:
            //
            // 1. Current user owns the Property
            //
            // OR
            //
            // 2. Current user has ACTIVE PropertyAccess
            //
            // OR
            //
            // 3. Current user has ACTIVE UnitOwnership
            //
            // IMPORTANT:
            //
            // UnitOwnership is intentionally NOT restricted by
            // property.organization.
            //
            // This supports:
            //
            // Green Residency
            //      |
            //      +-- Unit 101 -> Pratik
            //      |
            //      +-- Unit 102 -> Amit
            //      |
            //      +-- Unit 103 -> Pratik
            //
            // while Green Residency itself may belong to
            // Pratik Properties.
            // =====================================================

            Predicate accessPredicate;

            // =====================================================
            // PROPERTY OWNER ACCESS
            // =====================================================

            Predicate propertyOwnerPredicate =
                    cb.and(

                            cb.equal(
                                    root.get("property")
                                            .get("owner")
                                            .get("id"),
                                    userId),

                            cb.equal(
                                    root.get("property")
                                            .get("organization")
                                            .get("id"),
                                    organizationId)
                    );

            // =====================================================
            // PROPERTY ACCESS
            // =====================================================

            Subquery<Long> propertyAccessSubquery =
                    query.subquery(Long.class);

            javax.persistence.criteria.Root<PropertyAccess>
                    accessRoot =
                    propertyAccessSubquery.from(
                            PropertyAccess.class);

            propertyAccessSubquery.select(
                    cb.literal(1L));

            propertyAccessSubquery.where(

                    cb.equal(
                            accessRoot
                                    .get("property")
                                    .get("id"),
                            root.get("property")
                                    .get("id")),

                    cb.equal(
                            accessRoot
                                    .get("organization")
                                    .get("id"),
                            organizationId),

                    cb.equal(
                            accessRoot
                                    .get("user")
                                    .get("id"),
                            userId),

                    cb.equal(
                            accessRoot.get("status"),
                            PropertyAccessStatus.ACTIVE)
            );

            Predicate propertyAccessPredicate =
                    cb.exists(
                            propertyAccessSubquery);

            // =====================================================
            // UNIT OWNERSHIP
            // =====================================================

            Subquery<Long> unitOwnershipSubquery =
                    query.subquery(Long.class);

            javax.persistence.criteria.Root<UnitOwnership>
                    ownershipRoot =
                    unitOwnershipSubquery.from(
                            UnitOwnership.class);

            unitOwnershipSubquery.select(
                    cb.literal(1L));

            unitOwnershipSubquery.where(

                    /*
                     * Same Unit.
                     */
                    cb.equal(
                            ownershipRoot
                                    .get("unit")
                                    .get("id"),
                            root.get("id")),

                    /*
                     * Current authenticated user.
                     */
                    cb.equal(
                            ownershipRoot
                                    .get("user")
                                    .get("id"),
                            userId),

                    /*
                     * Only ACTIVE ownership grants access.
                     */
                    cb.equal(
                            ownershipRoot.get("status"),
                            UnitOwnershipStatus.ACTIVE)
            );

            Predicate unitOwnershipPredicate =
                    cb.exists(
                            unitOwnershipSubquery);

            // =====================================================
            // FINAL ACCESS PREDICATE
            // =====================================================

            if (owner) {

                /*
                 * OWNER still needs organization isolation.
                 *
                 * This preserves the normal organization model
                 * for the property owner.
                 */
                accessPredicate =
                        propertyOwnerPredicate;

            } else {

                /*
                 * Non-property owners can access a unit through:
                 *
                 * ACTIVE PropertyAccess
                 *
                 * OR
                 *
                 * ACTIVE UnitOwnership
                 */
                accessPredicate =
                        cb.or(
                                propertyAccessPredicate,
                                unitOwnershipPredicate);
            }

            predicate =
                    cb.and(
                            predicate,
                            accessPredicate);

            // =====================================================
            // FREE TEXT SEARCH
            // =====================================================

            if (search != null &&
                    !search.trim().isEmpty()) {

                String pattern =
                        "%"
                        + search.trim().toLowerCase()
                        + "%";

                predicate =
                        cb.and(
                                predicate,
                                cb.or(

                                        cb.like(
                                                cb.lower(
                                                        root.get(
                                                                "unitNumber")),
                                                pattern),

                                        cb.like(
                                                cb.lower(
                                                        root.get(
                                                                "property")
                                                                .get(
                                                                        "propertyName")),
                                                pattern),

                                        cb.like(
                                                cb.lower(
                                                        root.get(
                                                                "property")
                                                                .get(
                                                                        "city")),
                                                pattern),

                                        cb.like(
                                                cb.lower(
                                                        root.get(
                                                                "property")
                                                                .get(
                                                                        "state")),
                                                pattern),

                                        cb.like(
                                                cb.lower(
                                                        root.get(
                                                                "property")
                                                                .get(
                                                                        "postalCode")),
                                                pattern)
                                ));
            }

            // =====================================================
            // PROPERTY
            // =====================================================

            if (propertyId != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.equal(
                                        root.get("property")
                                                .get("id"),
                                        propertyId));
            }

            // =====================================================
            // STATUS
            // =====================================================

            if (status != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.equal(
                                        root.get("status"),
                                        status));
            }

            // =====================================================
            // RENT RANGE
            // =====================================================

            if (minMonthlyRent != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.greaterThanOrEqualTo(
                                        root.get(
                                                "monthlyRent"),
                                        minMonthlyRent));
            }

            if (maxMonthlyRent != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.lessThanOrEqualTo(
                                        root.get(
                                                "monthlyRent"),
                                        maxMonthlyRent));
            }

            // =====================================================
            // AREA RANGE
            // =====================================================

            if (minArea != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.greaterThanOrEqualTo(
                                        root.get("area"),
                                        minArea));
            }

            if (maxArea != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.lessThanOrEqualTo(
                                        root.get("area"),
                                        maxArea));
            }

            // =====================================================
            // BEDROOMS
            // =====================================================

            if (bedrooms != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.equal(
                                        root.get("bedrooms"),
                                        bedrooms));
            }

            // =====================================================
            // FLOOR
            // =====================================================

            if (floorNumber != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.equal(
                                        root.get("floorNumber"),
                                        floorNumber));
            }

            // =====================================================
            // PARKING
            // =====================================================

            if (parkingAvailable != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.equal(
                                        root.get(
                                                "parkingAvailable"),
                                        parkingAvailable));
            }

            // =====================================================
            // BALCONY
            // =====================================================

            if (balconyAvailable != null) {

                predicate =
                        cb.and(
                                predicate,
                                cb.equal(
                                        root.get(
                                                "balconyAvailable"),
                                        balconyAvailable));
            }

            return predicate;
        };
    }
}

