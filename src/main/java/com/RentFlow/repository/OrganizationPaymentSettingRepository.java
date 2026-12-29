
package com.RentFlow.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.RentFlow.entity.OrganizationPaymentSetting;

public interface OrganizationPaymentSettingRepository
        extends JpaRepository<OrganizationPaymentSetting, Long> {

    Optional<OrganizationPaymentSetting> findByOrganizationId(Long organizationId);
}
