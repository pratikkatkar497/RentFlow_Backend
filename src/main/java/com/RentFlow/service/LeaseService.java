package com.RentFlow.service;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.RentFlow.dto.request.CreateLeaseRequestDTO;
import com.RentFlow.dto.request.UpdateLeaseRequestDTO;
import com.RentFlow.dto.response.LeaseResponseDTO;
import com.RentFlow.enums.LeaseStatus;

public interface LeaseService {
	
	void updateExpiredLeases();

	void sendLeaseExpiryNotifications();

    LeaseResponseDTO createLease(
            CreateLeaseRequestDTO request,
            String email);

    LeaseResponseDTO getLeaseById(
            Long leaseId,
            String email);

    Page<LeaseResponseDTO> getMyLeases(
            String email,
            Pageable pageable);

    Page<LeaseResponseDTO> getMyLeasesByStatus(
            String email,
            LeaseStatus status,
            Pageable pageable);

    LeaseResponseDTO updateLease(
            Long leaseId,
            UpdateLeaseRequestDTO request,
            String email);

    LeaseResponseDTO activateLease(
            Long leaseId,
            String email);

    LeaseResponseDTO terminateLease(
            Long leaseId,
            String email);

    Page<LeaseResponseDTO> getTenantLeases(
            String email,
            Pageable pageable);

    LeaseResponseDTO getMyActiveLease(
            String email);

    Page<LeaseResponseDTO> filterLeases(
            String email,
            String search,
            LeaseStatus status,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable);
}