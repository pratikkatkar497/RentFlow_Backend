package com.RentFlow.dto.response;

public class PropertyDuplicateCandidateDTO {

    // =========================================================
    // Property ID
    // =========================================================

    private Long propertyId;

    // =========================================================
    // Property Information
    // =========================================================

    private String propertyName;

    private String addressLine1;

    private String addressLine2;

    private String city;

    private String state;

    private String country;

    private String postalCode;

    // =========================================================
    // Organization Information
    //
    // We intentionally expose only the organization name.
    //
    // We do NOT expose:
    // - organization ID
    // - owner ID
    // - user email
    // - phone
    //
    // This prevents unnecessary cross-organization data exposure.
    // =========================================================

    private String organizationName;

    // =========================================================
    // Whether this belongs to the currently logged-in user's
    // organization.
    // =========================================================

    private boolean sameOrganization;

    // =========================================================
    // Constructor
    // =========================================================

    public PropertyDuplicateCandidateDTO() {
    }

    // =========================================================
    // Getters / Setters
    // =========================================================

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }

    public String getPropertyName() {
        return propertyName;
    }

    public void setPropertyName(String propertyName) {
        this.propertyName = propertyName;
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

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public boolean isSameOrganization() {
        return sameOrganization;
    }

    public void setSameOrganization(boolean sameOrganization) {
        this.sameOrganization = sameOrganization;
    }
}