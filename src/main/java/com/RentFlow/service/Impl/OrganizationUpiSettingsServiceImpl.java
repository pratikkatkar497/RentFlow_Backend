
package com.RentFlow.service.Impl;

import java.util.Optional;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.dto.request.OrganizationUpiSettingsRequestDTO;
import com.RentFlow.dto.response.OrganizationUpiSettingsResponseDTO;
import com.RentFlow.entity.Organization;
import com.RentFlow.entity.OrganizationPaymentSetting;
import com.RentFlow.entity.User;
import com.RentFlow.enums.RoleType;
import com.RentFlow.exception.ResourceNotFoundException;
import com.RentFlow.repository.OrganizationPaymentSettingRepository;
import com.RentFlow.repository.UserRepository;
import com.RentFlow.service.OrganizationUpiSettingsService;

@Service
public class OrganizationUpiSettingsServiceImpl
        implements OrganizationUpiSettingsService {

    private final OrganizationPaymentSettingRepository settingsRepository;
    private final UserRepository userRepository;

    public OrganizationUpiSettingsServiceImpl(
            OrganizationPaymentSettingRepository settingsRepository,
            UserRepository userRepository) {
        this.settingsRepository = settingsRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public OrganizationUpiSettingsResponseDTO getMySettings() {

        User owner = getCurrentOwner();

        Optional<OrganizationPaymentSetting> setting =
                settingsRepository.findByOrganizationId(
                        owner.getOrganization().getId()
                );

        return setting.map(this::toResponse)
                .orElseGet(this::emptyResponse);
    }

    @Override
    @Transactional
    public OrganizationUpiSettingsResponseDTO saveMySettings(
            OrganizationUpiSettingsRequestDTO request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "UPI settings are required");
        }

        User owner = getCurrentOwner();
        Organization organization = owner.getOrganization();

        String payeeName = request.getPayeeName().trim();
        String upiId = request.getUpiId().trim();

        if (payeeName.isEmpty() || upiId.isEmpty()) {
            throw new IllegalArgumentException(
                    "Payee name and UPI ID are required");
        }

        OrganizationPaymentSetting setting =
                settingsRepository.findByOrganizationId(
                        organization.getId()
                ).orElseGet(OrganizationPaymentSetting::new);

        setting.setOrganization(organization);
        setting.setPayeeName(payeeName);
        setting.setUpiId(upiId);
        setting.setEnabled(request.isEnabled());

        return toResponse(settingsRepository.save(setting));
    }

    private User getCurrentOwner() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || "anonymousUser".equals(authentication.getName())) {
            throw new AccessDeniedException(
                    "Authentication required");
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (user.getRole() == null
                || user.getRole().getName() != RoleType.OWNER) {
            throw new AccessDeniedException(
                    "Only OWNER can manage UPI settings");
        }

        if (user.getOrganization() == null) {
            throw new ResourceNotFoundException(
                    "Owner organization not found");
        }

        return user;
    }

    private OrganizationUpiSettingsResponseDTO emptyResponse() {

        OrganizationUpiSettingsResponseDTO response =
                new OrganizationUpiSettingsResponseDTO();

        response.setConfigured(false);
        response.setEnabled(false);

        return response;
    }

    private OrganizationUpiSettingsResponseDTO toResponse(
            OrganizationPaymentSetting setting) {

        OrganizationUpiSettingsResponseDTO response =
                new OrganizationUpiSettingsResponseDTO();

        response.setConfigured(true);
        response.setPayeeName(setting.getPayeeName());
        response.setUpiId(setting.getUpiId());
        response.setEnabled(setting.isEnabled());

        return response;
    }
}
