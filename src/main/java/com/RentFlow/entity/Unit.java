package com.RentFlow.entity;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

import com.RentFlow.enums.UnitStatus;

@Entity
@Table(
        name = "units",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_unit_property_number",
                        columnNames = {
                                "property_id",
                                "unit_number"
                        })
        })
public class Unit extends BaseEntity {

    // =========================================================
    // Property
    // =========================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false)
    @JoinColumn(
            name = "property_id",
            nullable = false)
    private Property property;

    // =========================================================
    // Unit Owner
    //
    // This is the important new relationship.
    //
    // Property represents the physical building.
    // Unit represents the individually owned/rentable space.
    // =========================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false)
    @JoinColumn(
            name = "owner_id",
            nullable = false)
    private User owner;

    // =========================================================
    // Unit Number
    // =========================================================

    @Column(
            name = "unit_number",
            nullable = false,
            length = 50)
    private String unitNumber;

    // =========================================================
    // Floor
    // =========================================================

    @Column(
            name = "floor_number")
    private Integer floorNumber;

    // =========================================================
    // Bedrooms
    // =========================================================

    @Column(
            name = "bedrooms")
    private Integer bedrooms;

    // =========================================================
    // Bathrooms
    // =========================================================

    @Column(
            name = "bathrooms")
    private Integer bathrooms;

    // =========================================================
    // Area
    // =========================================================

    @Column(
            name = "area",
            precision = 10,
            scale = 2)
    private BigDecimal area;

    // =========================================================
    // Monthly Rent
    // =========================================================

    @Column(
            name = "monthly_rent",
            nullable = false,
            precision = 12,
            scale = 2)
    private BigDecimal monthlyRent;

    // =========================================================
    // Security Deposit
    // =========================================================

    @Column(
            name = "security_deposit",
            nullable = false,
            precision = 12,
            scale = 2)
    private BigDecimal securityDeposit;

    // =========================================================
    // Maintenance Charge
    // =========================================================

    @Column(
            name = "maintenance_charge",
            precision = 12,
            scale = 2)
    private BigDecimal maintenanceCharge;

    // =========================================================
    // Parking
    // =========================================================

    @Column(
            name = "parking_available",
            nullable = false)
    private boolean parkingAvailable = false;

    // =========================================================
    // Balcony
    // =========================================================

    @Column(
            name = "balcony_available",
            nullable = false)
    private boolean balconyAvailable = false;

    // =========================================================
    // Unit Status
    // =========================================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30)
    private UnitStatus status =
            UnitStatus.AVAILABLE;

    // =========================================================
    // Constructor
    // =========================================================

    public Unit() {
    }

    // =========================================================
    // Getters and Setters
    // =========================================================

    public Property getProperty() {
        return property;
    }

    public void setProperty(
            Property property) {

        this.property = property;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(
            User owner) {

        this.owner = owner;
    }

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

    public boolean isParkingAvailable() {
        return parkingAvailable;
    }

    public void setParkingAvailable(
            boolean parkingAvailable) {

        this.parkingAvailable =
                parkingAvailable;
    }

    public boolean isBalconyAvailable() {
        return balconyAvailable;
    }

    public void setBalconyAvailable(
            boolean balconyAvailable) {

        this.balconyAvailable =
                balconyAvailable;
    }

    public UnitStatus getStatus() {
        return status;
    }

    public void setStatus(
            UnitStatus status) {

        this.status = status;
    }
}