
package com.RentFlow.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.RentFlow.dto.request.CreateUnitRequestDTO;
import com.RentFlow.dto.request.UnitFilterRequestDTO;
import com.RentFlow.dto.request.UpdateUnitRequestDTO;
import com.RentFlow.dto.response.UnitResponseDTO;

public interface UnitService {

    UnitResponseDTO createUnit(
            Long propertyId,
            CreateUnitRequestDTO request);

    List<UnitResponseDTO> getUnitsByProperty(
            Long propertyId);

    UnitResponseDTO getUnitById(
            Long unitId);

    UnitResponseDTO updateUnit(
            Long unitId,
            UpdateUnitRequestDTO request);
    
    Page<UnitResponseDTO> filterUnits(
            UnitFilterRequestDTO request,
            Pageable pageable);
}

