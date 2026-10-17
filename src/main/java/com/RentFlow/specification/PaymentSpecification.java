package com.RentFlow.specification;

import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;

import org.springframework.data.jpa.domain.Specification;

import com.RentFlow.entity.Lease;
import com.RentFlow.entity.Payment;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.entity.User;
import com.RentFlow.enums.PaymentStatus;
import com.RentFlow.enums.UnitOwnershipStatus;

public class PaymentSpecification {

    private PaymentSpecification() {
    }

    /**
     * Returns payments that belong to units for which
     * the current user has ACTIVE UnitOwnership
     * inside the current user's organization.
     *
     * Security boundary:
     *
     * Payment
     *    ↓
     * Lease
     *    ↓
     * Unit
     *    ↑
     * ACTIVE UnitOwnership
     *    ↑
     * User + Organization
     */
    public static Specification<Payment> filterPayments(
            User currentUser,
            String search,
            PaymentStatus status) {

        return (root, query, criteriaBuilder) -> {

            Predicate predicate =
                    criteriaBuilder.conjunction();

            // =================================================
            // UNIT OWNERSHIP SECURITY
            // =================================================

            Subquery<Long> ownershipSubquery =
                    query.subquery(Long.class);

            Root<UnitOwnership> ownershipRoot =
                    ownershipSubquery.from(
                            UnitOwnership.class);

            ownershipSubquery.select(
                    ownershipRoot.get("id"));

            Predicate sameUnit =
                    criteriaBuilder.equal(
                            ownershipRoot.get("unit"),
                            root.get("lease")
                                    .get("unit")
                    );

            Predicate sameUser =
                    criteriaBuilder.equal(
                            ownershipRoot.get("user"),
                            currentUser
                    );

            Predicate activeOwnership =
                    criteriaBuilder.equal(
                            ownershipRoot.get("status"),
                            UnitOwnershipStatus.ACTIVE
                    );

            Predicate sameOrganization =
                    criteriaBuilder.equal(
                            ownershipRoot.get("organization"),
                            currentUser.getOrganization()
                    );

            ownershipSubquery.where(
                    criteriaBuilder.and(
                            sameUnit,
                            sameUser,
                            activeOwnership,
                            sameOrganization
                    )
            );

            predicate =
                    criteriaBuilder.and(
                            predicate,
                            criteriaBuilder.exists(
                                    ownershipSubquery
                            )
                    );

            // =================================================
            // SEARCH
            // =================================================

            if (search != null &&
                    !search.trim().isEmpty()) {

                String pattern =
                        "%"
                        + search.trim().toLowerCase()
                        + "%";

                Predicate tenantFirstName =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("lease")
                                                .get("tenant")
                                                .get("firstName")
                                ),
                                pattern
                        );

                Predicate tenantLastName =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("lease")
                                                .get("tenant")
                                                .get("lastName")
                                ),
                                pattern
                        );

                Predicate tenantEmail =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("lease")
                                                .get("tenant")
                                                .get("email")
                                ),
                                pattern
                        );

                Predicate tenantPhone =
                        criteriaBuilder.like(
                                root.get("lease")
                                        .get("tenant")
                                        .get("phone"),
                                pattern
                        );

                Predicate propertyName =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("lease")
                                                .get("unit")
                                                .get("property")
                                                .get("propertyName")
                                ),
                                pattern
                        );

                Predicate unitNumber =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("lease")
                                                .get("unit")
                                                .get("unitNumber")
                                ),
                                pattern
                        );

                Predicate transactionReference =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get(
                                                "transactionReference")
                                ),
                                pattern
                        );

                Predicate searchPredicate =
                        criteriaBuilder.or(
                                tenantFirstName,
                                tenantLastName,
                                tenantEmail,
                                tenantPhone,
                                propertyName,
                                unitNumber,
                                transactionReference
                        );

                predicate =
                        criteriaBuilder.and(
                                predicate,
                                searchPredicate
                        );
            }

            // =================================================
            // STATUS
            // =================================================

            if (status != null) {

                predicate =
                        criteriaBuilder.and(
                                predicate,
                                criteriaBuilder.equal(
                                        root.get("status"),
                                        status
                                )
                        );
            }

            return predicate;
        };
    }
}