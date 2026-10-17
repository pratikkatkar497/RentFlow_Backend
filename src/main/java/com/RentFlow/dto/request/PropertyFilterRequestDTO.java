package com.RentFlow.dto.request;

import com.RentFlow.enums.PropertyStatus;
import com.RentFlow.enums.PropertyType;

public class PropertyFilterRequestDTO {

    // =========================================================
    // FREE-TEXT SEARCH
    //
    // Searches across:
    // property name
    // description
    // address
    // city
    // state
    // country
    // postal code
    // =========================================================

    private String search;

    // =========================================================
    // EXACT / FIELD FILTERS
    // =========================================================

    private String city;

    private String state;

    private String country;

    private String postalCode;

    private String addressLine1;

    private String addressLine2;

    private PropertyType propertyType;

    private PropertyStatus status;

    // =========================================================
    // Constructor
    // =========================================================

    public PropertyFilterRequestDTO() {
    }

    // =========================================================
    // Getters / Setters
    // =========================================================

    public String getSearch() {
        return search;
    }

    public void setSearch(String search) {
        this.search = search;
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

    public PropertyType getPropertyType() {
        return propertyType;
    }

    public void setPropertyType(PropertyType propertyType) {
        this.propertyType = propertyType;
    }

    public PropertyStatus getStatus() {
        return status;
    }

    public void setStatus(PropertyStatus status) {
        this.status = status;
    }
}