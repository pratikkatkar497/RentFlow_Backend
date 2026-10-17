
package com.RentFlow.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import com.RentFlow.enums.UnitOwnershipStatus;

@Entity
@Table(name = "unit_ownership")
public class UnitOwnership extends BaseEntity {

    // =========================================================
    // Unit
    // =========================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false)
    @JoinColumn(
            name = "unit_id",
            nullable = false)
    private Unit unit;

    // =========================================================
    // Organization
    //
    // This identifies which RentFlow organization owns/manages
    // this particular unit.
    // =========================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false)
    @JoinColumn(
            name = "organization_id",
            nullable = false)
    private Organization organization;

    // =========================================================
    // User
    //
    // The actual user responsible for this unit.
    // =========================================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false)
    private User user;

    // =========================================================
    // Ownership Status
    // =========================================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30)
    private UnitOwnershipStatus status =
            UnitOwnershipStatus.ACTIVE;

    // =========================================================
    // Ownership Start Date
    // =========================================================

    @Column(
            name = "start_date",
            nullable = false)
    private LocalDate startDate;

    // =========================================================
    // Ownership End Date
    // =========================================================

    @Column(
            name = "end_date")
    private LocalDate endDate;

    // =========================================================
    // Granted At
    // =========================================================

    @Column(
            name = "granted_at",
            nullable = false)
    private LocalDateTime grantedAt;

    // =========================================================
    // Constructor
    // =========================================================

    public UnitOwnership() {
    }

    // =========================================================
    // Getters and Setters
    // =========================================================

    public Unit getUnit() {
        return unit;
    }

    public void setUnit(Unit unit) {
        this.unit = unit;
    }

    public Organization getOrganization() {
        return organization;
    }

    public void setOrganization(
            Organization organization) {

        this.organization = organization;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public UnitOwnershipStatus getStatus() {
        return status;
    }

    public void setStatus(
            UnitOwnershipStatus status) {

        this.status = status;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(
            LocalDate startDate) {

        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(
            LocalDate endDate) {

        this.endDate = endDate;
    }

    public LocalDateTime getGrantedAt() {
        return grantedAt;
    }

    public void setGrantedAt(
            LocalDateTime grantedAt) {

        this.grantedAt = grantedAt;
    }
}
