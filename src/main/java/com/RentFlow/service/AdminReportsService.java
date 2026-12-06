
package com.RentFlow.service;

import java.time.LocalDate;

import com.RentFlow.dto.response.AdminReportsResponseDTO;

public interface AdminReportsService {

    AdminReportsResponseDTO getReports(
            LocalDate startDate,
            LocalDate endDate);
}
