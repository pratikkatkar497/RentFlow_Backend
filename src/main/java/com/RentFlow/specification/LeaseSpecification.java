package com.RentFlow.specification;

import java.time.LocalDate;

import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;
import javax.persistence.criteria.Subquery;

import org.springframework.data.jpa.domain.Specification;

import com.RentFlow.entity.Lease;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.entity.User;
import com.RentFlow.enums.LeaseStatus;
import com.RentFlow.enums.UnitOwnershipStatus;

public class LeaseSpecification {

    private LeaseSpecification() {
    }

    public static Specification<Lease> filterLeases(
            User owner,
            String search,
            LeaseStatus status,
            LocalDate startDate,
            LocalDate endDate) {

        return (root, query, criteriaBuilder) -> {

            Predicate predicate =
                    criteriaBuilder.conjunction();

            // =====================================================
            // UNIT OWNERSHIP ISOLATION
            // =====================================================
            //
            // Lease
            //   -> Unit
            //
            // UnitOwnership
            //   -> Unit
            //   -> User
            //   -> Organization
            //
            // Only an ACTIVE UnitOwnership belonging to the
            // authenticated user and his organization can access
            // the lease.
            //
            // We use a subquery because UnitOwnership is currently
            // not required to be mapped as a collection inside Unit.
            // =====================================================

            Subquery<Long> ownershipSubquery =
                    query.subquery(Long.class);

            Root<UnitOwnership> ownershipRoot =
                    ownershipSubquery.from(
                            UnitOwnership.class);

            ownershipSubquery
                    .select(
                            ownershipRoot
                                    .get("id"));

            Predicate sameUnit =
                    criteriaBuilder.equal(
                            ownershipRoot
                                    .get("unit"),
                            root.get("unit"));

            Predicate sameUser =
                    criteriaBuilder.equal(
                            ownershipRoot
                                    .get("user"),
                            owner);

            Predicate activeOwnership =
                    criteriaBuilder.equal(
                            ownershipRoot
                                    .get("status"),
                            UnitOwnershipStatus.ACTIVE);

            Predicate sameOrganization =
                    criteriaBuilder.equal(
                            ownershipRoot
                                    .get("organization"),
                                    owner.getOrganization());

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
                                    ownershipSubquery)
                    );

            // =====================================================
            // SEARCH
            // =====================================================
            //
            // Searches:
            //
            // Tenant first name
            // Tenant last name
            // Tenant email
            // Tenant phone
            // Unit number
            // Property name
            // =====================================================

            if (search != null &&
                    !search.trim().isEmpty()) {

                String searchPattern =
                        "%" +
                        search.trim().toLowerCase() +
                        "%";

                Predicate tenantFirstName =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("tenant")
                                                .get("firstName")),
                                searchPattern
                        );

                Predicate tenantLastName =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("tenant")
                                                .get("lastName")),
                                searchPattern
                        );

                Predicate tenantEmail =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("tenant")
                                                .get("email")),
                                searchPattern
                        );

                Predicate tenantPhone =
                        criteriaBuilder.like(
                                root.get("tenant")
                                        .get("phone"),
                                searchPattern
                        );

                Predicate unitNumber =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("unit")
                                                .get("unitNumber")),
                                searchPattern
                        );

                Predicate propertyName =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("unit")
                                                .get("property")
                                                .get("propertyName")),
                                searchPattern
                        );

                Predicate searchPredicate =
                        criteriaBuilder.or(
                                tenantFirstName,
                                tenantLastName,
                                tenantEmail,
                                tenantPhone,
                                unitNumber,
                                propertyName
                        );

                predicate =
                        criteriaBuilder.and(
                                predicate,
                                searchPredicate
                        );
            }

            // =====================================================
            // STATUS
            // =====================================================

            if (status != null) {

                predicate =
                        criteriaBuilder.and(
                                predicate,
                                criteriaBuilder.equal(
                                        root.get("status"),
                                        status)
                        );
            }

            // =====================================================
            // START DATE
            // =====================================================

            if (startDate != null) {

                predicate =
                        criteriaBuilder.and(
                                predicate,
                                criteriaBuilder.greaterThanOrEqualTo(
                                        root.get("startDate"),
                                        startDate)
                        );
            }

            // =====================================================
            // END DATE
            // =====================================================

            if (endDate != null) {

                predicate =
                        criteriaBuilder.and(
                                predicate,
                                criteriaBuilder.lessThanOrEqualTo(
                                        root.get("endDate"),
                                        endDate)
                        );
            }

            return predicate;
        };
    }
}