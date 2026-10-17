package com.RentFlow.service;

import com.RentFlow.dto.request.PropertyRequestDTO;
import com.RentFlow.dto.response.PropertyDuplicateCheckResponseDTO;

public interface PropertyDuplicateCheckService {

    PropertyDuplicateCheckResponseDTO
    checkForPossibleDuplicate(
            PropertyRequestDTO request);
}