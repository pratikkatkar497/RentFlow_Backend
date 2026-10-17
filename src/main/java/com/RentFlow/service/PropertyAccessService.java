package com.RentFlow.service;

import java.util.List;

import com.RentFlow.dto.response.PropertyAccessResponseDTO;

public interface PropertyAccessService {

    PropertyAccessResponseDTO grantManagerAccess(
            Long propertyId,
            Long managerUserId);

    void revokeManagerAccess(
            Long propertyId,
            Long managerUserId);

    List<PropertyAccessResponseDTO> getPropertyAccess(
            Long propertyId);
}