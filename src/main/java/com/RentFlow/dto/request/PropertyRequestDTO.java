package com.RentFlow.dto.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import com.RentFlow.enums.PropertyType;

public class PropertyRequestDTO {

    // =========================================================
    // Property Name
    // =========================================================

    @NotBlank(message = "Property name is required")
    @Size(
            max = 150,
            message = "Property name cannot exceed 150 characters")
    private String propertyName;

    // =========================================================
    // Description
    // =========================================================

    @Size(
            max = 1000,
            message = "Description cannot exceed 1000 characters")
    private String description;

    // =========================================================
    // Property Type
    // =========================================================

    @NotNull(message = "Property type is required")
    private PropertyType propertyType;

    // =========================================================
    // Address
    // =========================================================

    @NotBlank(message = "Address line 1 is required")
    @Size(
            max = 255,
            message = "Address line 1 cannot exceed 255 characters")
    private String addressLine1;

    @Size(
            max = 255,
            message = "Address line 2 cannot exceed 255 characters")
    private String addressLine2;

    @NotBlank(message = "City is required")
    @Size(
            max = 100,
            message = "City cannot exceed 100 characters")
    private String city;

    @NotBlank(message = "State is required")
    @Size(
            max = 100,
            message = "State cannot exceed 100 characters")
    private String state;

    @NotBlank(message = "Country is required")
    @Size(
            max = 100,
            message = "Country cannot exceed 100 characters")
    private String country;

    @NotBlank(message = "Postal code is required")
    @Size(
            max = 20,
            message = "Postal code cannot exceed 20 characters")
    private String postalCode;

    // =========================================================
    // Constructor
    // =========================================================

    public PropertyRequestDTO() {
    }

    // =========================================================
    // Getters / Setters
    // =========================================================

    public String getPropertyName() {
        return propertyName;
    }

    public void setPropertyName(
            String propertyName) {

        this.propertyName = propertyName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(
            String description) {

        this.description = description;
    }

    public PropertyType getPropertyType() {
        return propertyType;
    }

    public void setPropertyType(
            PropertyType propertyType) {

        this.propertyType = propertyType;
    }

    public String getAddressLine1() {
        return addressLine1;
    }

    public void setAddressLine1(
            String addressLine1) {

        this.addressLine1 = addressLine1;
    }

    public String getAddressLine2() {
        return addressLine2;
    }

    public void setAddressLine2(
            String addressLine2) {

        this.addressLine2 = addressLine2;
    }

    public String getCity() {
        return city;
    }

    public void setCity(
            String city) {

        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(
            String state) {

        this.state = state;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(
            String country) {

        this.country = country;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(
            String postalCode) {

        this.postalCode = postalCode;
    }
}