
package com.RentFlow.specification;

import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Subquery;

import org.springframework.data.jpa.domain.Specification;

import com.RentFlow.entity.Tenant;
import com.RentFlow.entity.UnitOwnership;
import com.RentFlow.enums.TenantStatus;
import com.RentFlow.enums.UnitOwnershipStatus;

public class TenantSpecification {

    private TenantSpecification() {
    }

    public static Specification<Tenant> filterTenants(
            Long organizationId,
            String search,
            TenantStatus status,
            String occupation,
            String companyName) {

        return (root, query, criteriaBuilder) -> {

            Predicate predicate =
                    criteriaBuilder.conjunction();

            // =================================================
            // UNIT OWNERSHIP ORGANIZATION ISOLATION
            // =================================================

            predicate = criteriaBuilder.and(
                    predicate,
                    criteriaBuilder.isNotNull(root.get("unit"))
            );

            Subquery<Long> ownershipSubquery =
                    query.subquery(Long.class);

            javax.persistence.criteria.Root<UnitOwnership>
                    ownershipRoot =
                    ownershipSubquery.from(UnitOwnership.class);

            ownershipSubquery.select(
                    ownershipRoot.get("id")
            );

            ownershipSubquery.where(

                    criteriaBuilder.equal(
                            ownershipRoot.get("unit").get("id"),
                            root.get("unit").get("id")
                    ),

                    criteriaBuilder.equal(
                            ownershipRoot.get("organization").get("id"),
                            organizationId
                    ),

                    criteriaBuilder.equal(
                            ownershipRoot.get("status"),
                            UnitOwnershipStatus.ACTIVE
                    )
            );

            predicate = criteriaBuilder.and(
                    predicate,
                    criteriaBuilder.exists(ownershipSubquery)
            );

            // =================================================
            // SEARCH
            // =================================================

            if (search != null && !search.trim().isEmpty()) {

                String searchPattern =
                        "%" + search.trim().toLowerCase() + "%";

                Predicate firstName =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("firstName")),
                                searchPattern
                        );

                Predicate lastName =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("lastName")),
                                searchPattern
                        );

                Predicate email =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("email")),
                                searchPattern
                        );

                Predicate phone =
                        criteriaBuilder.like(
                                root.get("phone"),
                                searchPattern
                        );

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.or(
                                firstName,
                                lastName,
                                email,
                                phone
                        )
                );
            }

            // =================================================
            // STATUS
            // =================================================

            if (status != null) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                root.get("status"),
                                status
                        )
                );
            }

            // =================================================
            // OCCUPATION
            // =================================================

            if (occupation != null &&
                    !occupation.trim().isEmpty()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("occupation")),
                                "%" + occupation.trim().toLowerCase() + "%"
                        )
                );
            }

            // =================================================
            // COMPANY
            // =================================================

            if (companyName != null &&
                    !companyName.trim().isEmpty()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("companyName")),
                                "%" + companyName.trim().toLowerCase() + "%"
                        )
                );
            }

            return predicate;
        };
    }
}
