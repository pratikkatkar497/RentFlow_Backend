package com.RentFlow.service;

import java.util.List;

import com.RentFlow.dto.request.CreateAnnouncementRequestDTO;
import com.RentFlow.dto.response.AnnouncementResponseDTO;

public interface AnnouncementService {

    AnnouncementResponseDTO sendAnnouncement(
            CreateAnnouncementRequestDTO request);

    List<AnnouncementResponseDTO> getAnnouncementHistory();
}