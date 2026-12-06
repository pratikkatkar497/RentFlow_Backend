
package com.RentFlow.service;

import java.time.LocalDate;

import com.RentFlow.dto.response.OwnerReportResponseDTO;

public interface OwnerReportService {

    OwnerReportResponseDTO getOwnerReport(
            LocalDate startDate,
            LocalDate endDate
    );
}
