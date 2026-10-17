package com.RentFlow.specification;

import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Subquery;

import org.springframework.data.jpa.domain.Specification;

import com.RentFlow.entity.Property;
import com.RentFlow.entity.PropertyAccess;
import com.RentFlow.enums.PropertyAccessStatus;
import com.RentFlow.enums.PropertyStatus;
import com.RentFlow.enums.PropertyType;

public class PropertySpecification {

    private PropertySpecification() {
    }

    public static Specification<Property> filterProperties(
            Long organizationId,
            Long userId,
            boolean ownerAccess,
            String search,
            String city,
            String state,
            String country,
            String postalCode,
            String addressLine1,
            String addressLine2,
            PropertyType propertyType,
            PropertyStatus status) {

        return (root, query, criteriaBuilder) -> {

            Predicate predicate =
                    criteriaBuilder.conjunction();

            // =====================================================
            // ORGANIZATION ISOLATION
            // =====================================================

            predicate = criteriaBuilder.and(
                    predicate,
                    criteriaBuilder.equal(
                            root.get("organization").get("id"),
                            organizationId));

            // =====================================================
            // PROPERTY ACCESS
            //
            // OWNER:
            //     Can access all properties belonging to the
            //     organization.
            //
            // MANAGER:
            //     Can access only properties having ACTIVE
            //     PropertyAccess for the current user.
            // =====================================================

            if (!ownerAccess) {

                Subquery<Long> accessSubquery =
                        query.subquery(Long.class);

                javax.persistence.criteria.Root<PropertyAccess>
                        accessRoot =
                        accessSubquery.from(
                                PropertyAccess.class);

                accessSubquery.select(
                        criteriaBuilder.literal(1L));

                Predicate sameProperty =
                        criteriaBuilder.equal(
                                accessRoot
                                        .get("property")
                                        .get("id"),
                                root.get("id"));

                Predicate sameOrganization =
                        criteriaBuilder.equal(
                                accessRoot
                                        .get("organization")
                                        .get("id"),
                                organizationId);

                Predicate sameUser =
                        criteriaBuilder.equal(
                                accessRoot
                                        .get("user")
                                        .get("id"),
                                userId);

                Predicate activeAccess =
                        criteriaBuilder.equal(
                                accessRoot.get("status"),
                                PropertyAccessStatus.ACTIVE);

                accessSubquery.where(
                        criteriaBuilder.and(
                                sameProperty,
                                sameOrganization,
                                sameUser,
                                activeAccess));

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.exists(
                                accessSubquery));
            }

            // =====================================================
            // FREE-TEXT SEARCH
            //
            // Search across all useful property information.
            //
            // Example:
            //
            // ?search=wakad
            //
            // can match:
            // city
            // addressLine1
            // addressLine2
            // state
            // etc.
            // =====================================================

            if (search != null &&
                    !search.trim().isEmpty()) {

                String searchPattern =
                        "%"
                        + search.trim().toLowerCase()
                        + "%";

                Predicate propertyName =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("propertyName")),
                                searchPattern);

                Predicate description =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("description")),
                                searchPattern);

                Predicate addressLine1Search =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("addressLine1")),
                                searchPattern);

                Predicate addressLine2Search =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("addressLine2")),
                                searchPattern);

                Predicate citySearch =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("city")),
                                searchPattern);

                Predicate stateSearch =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("state")),
                                searchPattern);

                Predicate countrySearch =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("country")),
                                searchPattern);

                Predicate postalCodeSearch =
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("postalCode")),
                                searchPattern);

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.or(
                                propertyName,
                                description,
                                addressLine1Search,
                                addressLine2Search,
                                citySearch,
                                stateSearch,
                                countrySearch,
                                postalCodeSearch));
            }

            // =====================================================
            // CITY
            // =====================================================

            if (city != null &&
                    !city.trim().isEmpty()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(
                                        root.get("city")),
                                city.trim().toLowerCase()));
            }

            // =====================================================
            // STATE
            // =====================================================

            if (state != null &&
                    !state.trim().isEmpty()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(
                                        root.get("state")),
                                state.trim().toLowerCase()));
            }

            // =====================================================
            // COUNTRY
            // =====================================================

            if (country != null &&
                    !country.trim().isEmpty()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(
                                        root.get("country")),
                                country.trim().toLowerCase()));
            }

            // =====================================================
            // POSTAL CODE
            // =====================================================

            if (postalCode != null &&
                    !postalCode.trim().isEmpty()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(
                                        root.get("postalCode")),
                                postalCode.trim().toLowerCase()));
            }

            // =====================================================
            // ADDRESS LINE 1
            // =====================================================

            if (addressLine1 != null &&
                    !addressLine1.trim().isEmpty()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("addressLine1")),
                                "%"
                                + addressLine1.trim().toLowerCase()
                                + "%"));
            }

            // =====================================================
            // ADDRESS LINE 2
            // =====================================================

            if (addressLine2 != null &&
                    !addressLine2.trim().isEmpty()) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.like(
                                criteriaBuilder.lower(
                                        root.get("addressLine2")),
                                "%"
                                + addressLine2.trim().toLowerCase()
                                + "%"));
            }

            // =====================================================
            // PROPERTY TYPE
            // =====================================================

            if (propertyType != null) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                root.get("propertyType"),
                                propertyType));
            }

            // =====================================================
            // PROPERTY STATUS
            // =====================================================

            if (status != null) {

                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                root.get("status"),
                                status));
            }

            return predicate;
        };
    }
}