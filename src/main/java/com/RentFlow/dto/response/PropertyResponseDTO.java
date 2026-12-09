
package com.RentFlow.dto.response;

import java.math.BigDecimal;

import com.RentFlow.enums.PropertyStatus;
import com.RentFlow.enums.PropertyType;

public class PropertyResponseDTO {
	
	private Long ownerId;
	private String ownerName;

	private boolean canManagePropertyMaster;
    // =========================================================
    // Basic Property Information
    // =========================================================

    private Long id;

    private String propertyName;

    private String description;

    private PropertyType propertyType;

    // =========================================================
    // Address
    // =========================================================

    private String addressLine1;

    private String addressLine2;

    private String city;

    private String state;

    private String country;

    private String postalCode;

    // =========================================================
    // Property Status
    // =========================================================

    private PropertyStatus status;

    // =========================================================
    // Unit Summary
    // =========================================================

    private Long totalUnits;

    private Long availableUnits;

    private Long occupiedUnits;

    private Long maintenanceUnits;

    private Long inactiveUnits;

    // =========================================================
    // Unit Financial Summary
    // =========================================================

    private BigDecimal minRent;

    private BigDecimal maxRent;

    // =========================================================
    // Unit Area Summary
    // =========================================================

    private BigDecimal minArea;

    private BigDecimal maxArea;

    // =========================================================
    // Unit Bedroom Summary
    // =========================================================

    private Integer minBedrooms;

    private Integer maxBedrooms;

    // =========================================================
    // Constructor
    // =========================================================

    public PropertyResponseDTO() {
    }

    // =========================================================
    // Basic Property Information
    // =========================================================
    
    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    
    public boolean isCanManagePropertyMaster() {
        return canManagePropertyMaster;
    }

    public void setCanManagePropertyMaster(
            boolean canManagePropertyMaster) {
        this.canManagePropertyMaster = canManagePropertyMaster;
    }
    public PropertyType getPropertyType() {
        return propertyType;
    }
    

    public void setPropertyType(PropertyType propertyType) {
        this.propertyType = propertyType;
    }

    // =========================================================
    // Address
    // =========================================================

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

    // =========================================================
    // Property Status
    // =========================================================

    public PropertyStatus getStatus() {
        return status;
    }

    public void setStatus(PropertyStatus status) {
        this.status = status;
    }

    // =========================================================
    // Unit Summary
    // =========================================================

    public Long getTotalUnits() {
        return totalUnits;
    }

    public void setTotalUnits(Long totalUnits) {
        this.totalUnits = totalUnits;
    }

    public Long getAvailableUnits() {
        return availableUnits;
    }

    public void setAvailableUnits(Long availableUnits) {
        this.availableUnits = availableUnits;
    }

    public Long getOccupiedUnits() {
        return occupiedUnits;
    }

    public void setOccupiedUnits(Long occupiedUnits) {
        this.occupiedUnits = occupiedUnits;
    }

    public Long getMaintenanceUnits() {
        return maintenanceUnits;
    }

    public void setMaintenanceUnits(Long maintenanceUnits) {
        this.maintenanceUnits = maintenanceUnits;
    }

    public Long getInactiveUnits() {
        return inactiveUnits;
    }

    public void setInactiveUnits(Long inactiveUnits) {
        this.inactiveUnits = inactiveUnits;
    }

    // =========================================================
    // Unit Financial Summary
    // =========================================================

    public BigDecimal getMinRent() {
        return minRent;
    }

    public void setMinRent(BigDecimal minRent) {
        this.minRent = minRent;
    }

    public BigDecimal getMaxRent() {
        return maxRent;
    }

    public void setMaxRent(BigDecimal maxRent) {
        this.maxRent = maxRent;
    }

    // =========================================================
    // Unit Area Summary
    // =========================================================

    public BigDecimal getMinArea() {
        return minArea;
    }

    public void setMinArea(BigDecimal minArea) {
        this.minArea = minArea;
    }

    public BigDecimal getMaxArea() {
        return maxArea;
    }

    public void setMaxArea(BigDecimal maxArea) {
        this.maxArea = maxArea;
    }

    // =========================================================
    // Unit Bedroom Summary
    // =========================================================

    public Integer getMinBedrooms() {
        return minBedrooms;
    }

    public void setMinBedrooms(Integer minBedrooms) {
        this.minBedrooms = minBedrooms;
    }

    public Integer getMaxBedrooms() {
        return maxBedrooms;
    }

    public void setMaxBedrooms(Integer maxBedrooms) {
        this.maxBedrooms = maxBedrooms;
    }
}

