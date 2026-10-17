package com.RentFlow.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.Index;
import javax.persistence.UniqueConstraint;

import com.RentFlow.enums.PropertyStatus;
import com.RentFlow.enums.PropertyType;

@Entity
@Table(
        name = "properties",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_property_org_physical_identity",
                        columnNames = {
                                "organization_id",
                                "physical_identity_key"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_property_organization",
                        columnList = "organization_id"
                ),
                @Index(
                        name = "idx_property_org_status",
                        columnList = "organization_id,status"
                ),
                @Index(
                        name = "idx_property_org_city",
                        columnList = "organization_id,city"
                ),
                @Index(
                        name = "idx_property_org_physical_identity",
                        columnList = "organization_id,physical_identity_key"
                )
        }
)
public class Property extends BaseEntity {

    // =========================================================
    // Property Information
    // =========================================================

	@Column(
	        nullable = false,
	        length = 150
	)
    private String propertyName;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropertyType propertyType;

    // =========================================================
    // Address
    // =========================================================

    @Column(nullable = false)
    private String addressLine1;

    @Column(length = 255)
    private String addressLine2;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 100)
    private String state;

    @Column(nullable = false, length = 100)
    private String country;

    /*
     * Keep this aligned with PropertyRequestDTO.
     */
    @Column(
            nullable = false,
            length = 20
    )
    private String postalCode;

    // =========================================================
    // Property Status
    // =========================================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PropertyStatus status;

    // =========================================================
    // Organization
    //
    // Organization is the SaaS tenant boundary.
    //
    // It represents the organization that registered/manages
    // this Property record inside RentFlow.
    //
    // It is NOT automatically legal ownership of every unit.
    // UnitOwnership handles unit-level ownership/control.
    // =========================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "organization_id",
            nullable = false
    )
    private Organization organization;

    // =========================================================
    // Physical Identity
    //
    // Generated from normalized physical address information.
    //
    // Property name is intentionally excluded because the same
    // physical property can be renamed.
    //
    // This is a duplicate-detection mechanism.
    // It is NOT legal proof of property ownership.
    // =========================================================

    @Column(
            name = "physical_identity_key",
            nullable = false,
            length = 500
    )
    private String physicalIdentityKey;

    // =========================================================
    // Legacy / Compatibility Owner
    //
    // TEMPORARY FIELD.
    //
    // Existing Tenant, Unit and other services still depend
    // on property.owner.
    //
    // It must NOT be used as the final authorization boundary.
    //
    // Final authorization should be:
    //
    // authenticated user
    //       ↓
    // organization
    //       ↓
    // property / property access
    //
    // This field will be removed after dependent modules are
    // migrated.
    // =========================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "owner_id",
            nullable = false
    )
    private User owner;

    // =========================================================
    // Constructor
    // =========================================================

    public Property() {
    }

    // =========================================================
    // Getters and Setters
    // =========================================================

    public String getPropertyName() {
        return propertyName;
    }

    public void setPropertyName(String propertyName) {
        this.propertyName = propertyName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public PropertyType getPropertyType() {
        return propertyType;
    }

    public void setPropertyType(PropertyType propertyType) {
        this.propertyType = propertyType;
    }

    public String getAddressLine1() {
        return addressLine1;
    }

    public void setAddressLine1(String addressLine1) {
        this.addressLine1 = addressLine1;
    }

    public String getAddressLine2() {
        return addressLine2;
    }

    public void setAddressLine2(String addressLine2) {
        this.addressLine2 = addressLine2;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public PropertyStatus getStatus() {
        return status;
    }

    public void setStatus(PropertyStatus status) {
        this.status = status;
    }

    public Organization getOrganization() {
        return organization;
    }

    public void setOrganization(Organization organization) {
        this.organization = organization;
    }

    public String getPhysicalIdentityKey() {
        return physicalIdentityKey;
    }

    public void setPhysicalIdentityKey(String physicalIdentityKey) {
        this.physicalIdentityKey = physicalIdentityKey;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }
}