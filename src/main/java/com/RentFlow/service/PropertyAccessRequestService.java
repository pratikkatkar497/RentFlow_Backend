
package com.RentFlow.service;

import java.util.List;

import com.RentFlow.dto.response.PropertyAccessRequestResponseDTO;

public interface PropertyAccessRequestService {

    PropertyAccessRequestResponseDTO requestAccess(
            Long propertyId,
            String message);

    PropertyAccessRequestResponseDTO approveRequest(
            Long requestId,
            String reviewNote);

    PropertyAccessRequestResponseDTO rejectRequest(
            Long requestId,
            String reviewNote);

    void cancelRequest(Long requestId);

    List<PropertyAccessRequestResponseDTO> getMyRequests();

    List<PropertyAccessRequestResponseDTO> getIncomingRequests();

    List<PropertyAccessRequestResponseDTO> getPendingRequests(
            Long propertyId);
}
