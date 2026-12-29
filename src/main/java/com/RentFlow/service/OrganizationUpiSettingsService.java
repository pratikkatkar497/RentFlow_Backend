
package com.RentFlow.service;

import com.RentFlow.dto.request.OrganizationUpiSettingsRequestDTO;
import com.RentFlow.dto.response.OrganizationUpiSettingsResponseDTO;

public interface OrganizationUpiSettingsService {

    OrganizationUpiSettingsResponseDTO getMySettings();

    OrganizationUpiSettingsResponseDTO saveMySettings(
            OrganizationUpiSettingsRequestDTO request
    );
}
