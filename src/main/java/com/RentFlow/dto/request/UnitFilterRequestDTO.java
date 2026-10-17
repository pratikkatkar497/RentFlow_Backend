package com.RentFlow.dto.request;

import java.math.BigDecimal;

import com.RentFlow.enums.UnitStatus;

public class UnitFilterRequestDTO {

    private String search;

    private Long propertyId;

    private UnitStatus status;

    private BigDecimal minMonthlyRent;

    private BigDecimal maxMonthlyRent;

    private BigDecimal minArea;

    private BigDecimal maxArea;

    private Integer bedrooms;

    private Integer floorNumber;

    private Boolean parkingAvailable;

    private Boolean balconyAvailable;

    public UnitFilterRequestDTO() {
    }

    public String getSearch() {
        return search;
    }

    public void setSearch(String search) {
        this.search = search;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }

    public UnitStatus getStatus() {
        return status;
    }

    public void setStatus(UnitStatus status) {
        this.status = status;
    }

    public BigDecimal getMinMonthlyRent() {
        return minMonthlyRent;
    }

    public void setMinMonthlyRent(
            BigDecimal minMonthlyRent) {

        this.minMonthlyRent = minMonthlyRent;
    }

    public BigDecimal getMaxMonthlyRent() {
        return maxMonthlyRent;
    }

    public void setMaxMonthlyRent(
            BigDecimal maxMonthlyRent) {

        this.maxMonthlyRent = maxMonthlyRent;
    }

    public BigDecimal getMinArea() {
        return minArea;
    }

    public void setMinArea(
            BigDecimal minArea) {

        this.minArea = minArea;
    }

    public BigDecimal getMaxArea() {
        return maxArea;
    }

    public void setMaxArea(
            BigDecimal maxArea) {

        this.maxArea = maxArea;
    }

    public Integer getBedrooms() {
        return bedrooms;
    }

    public void setBedrooms(
            Integer bedrooms) {

        this.bedrooms = bedrooms;
    }

    public Integer getFloorNumber() {
        return floorNumber;
    }

    public void setFloorNumber(
            Integer floorNumber) {

        this.floorNumber = floorNumber;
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