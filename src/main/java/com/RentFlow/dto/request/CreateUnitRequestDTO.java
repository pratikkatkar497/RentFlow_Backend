
package com.RentFlow.dto.request;

import java.math.BigDecimal;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

public class CreateUnitRequestDTO {

    // =========================================================
    // Unit Number
    // =========================================================

    @NotBlank(
            message = "Unit number is required")
    @Size(
            max = 50,
            message = "Unit number must not exceed 50 characters")
    @Pattern(
            regexp = "^[A-Za-z0-9][A-Za-z0-9\\-/ ]*$",
            message = "Unit number contains invalid characters")
    private String unitNumber;

    // =========================================================
    // Floor Number
    // =========================================================

    @Min(
            value = 0,
            message = "Floor number cannot be negative")
    private Integer floorNumber;

    // =========================================================
    // Bedrooms
    // =========================================================

    @Min(
            value = 0,
            message = "Bedrooms cannot be negative")
    private Integer bedrooms;

    // =========================================================
    // Bathrooms
    // =========================================================

    @Min(
            value = 0,
            message = "Bathrooms cannot be negative")
    private Integer bathrooms;

    // =========================================================
    // Area
    // =========================================================

    @DecimalMin(
            value = "0.01",
            message = "Area must be greater than 0")
    private BigDecimal area;

    // =========================================================
    // Monthly Rent
    // =========================================================

    @NotNull(
            message = "Monthly rent is required")
    @DecimalMin(
            value = "0.01",
            message = "Monthly rent must be greater than 0")
    private BigDecimal monthlyRent;

    // =========================================================
    // Security Deposit
    // =========================================================

    @DecimalMin(
            value = "0.00",
            message = "Security deposit cannot be negative")
    private BigDecimal securityDeposit;

    // =========================================================
    // Maintenance Charge
    // =========================================================

    @DecimalMin(
            value = "0.00",
            message = "Maintenance charge cannot be negative")
    private BigDecimal maintenanceCharge;

    // =========================================================
    // Parking
    // =========================================================

    private Boolean parkingAvailable = false;

    // =========================================================
    // Balcony
    // =========================================================

    private Boolean balconyAvailable = false;

    // =========================================================
    // Constructor
    // =========================================================

    public CreateUnitRequestDTO() {
    }

    // =========================================================
    // Getters and Setters
    // =========================================================

    public String getUnitNumber() {
        return unitNumber;
    }

    public void setUnitNumber(
            String unitNumber) {

        this.unitNumber = unitNumber;
    }

    public Integer getFloorNumber() {
        return floorNumber;
    }

    public void setFloorNumber(
            Integer floorNumber) {

        this.floorNumber = floorNumber;
    }

    public Integer getBedrooms() {
        return bedrooms;
    }

    public void setBedrooms(
            Integer bedrooms) {

        this.bedrooms = bedrooms;
    }

    public Integer getBathrooms() {
        return bathrooms;
    }

    public void setBathrooms(
            Integer bathrooms) {

        this.bathrooms = bathrooms;
    }

    public BigDecimal getArea() {
        return area;
    }

    public void setArea(
            BigDecimal area) {

        this.area = area;
    }

    public BigDecimal getMonthlyRent() {
        return monthlyRent;
    }

    public void setMonthlyRent(
            BigDecimal monthlyRent) {

        this.monthlyRent = monthlyRent;
    }

    public BigDecimal getSecurityDeposit() {
        return securityDeposit;
    }

    public void setSecurityDeposit(
            BigDecimal securityDeposit) {

        this.securityDeposit =
                securityDeposit;
    }

    public BigDecimal getMaintenanceCharge() {
        return maintenanceCharge;
    }

    public void setMaintenanceCharge(
            BigDecimal maintenanceCharge) {

        this.maintenanceCharge =
                maintenanceCharge;
    }

    public Boolean getParkingAvailable() {
        return parkingAvailable;
    }

    public void setParkingAvailable(
            Boolean parkingAvailable) {

        this.parkingAvailable =
                parkingAvailable;
    }

    public Boolean getBalconyAvailable() {
        return balconyAvailable;
    }

    public void setBalconyAvailable(
            Boolean balconyAvailable) {

        this.balconyAvailable =
                balconyAvailable;
    }
}

