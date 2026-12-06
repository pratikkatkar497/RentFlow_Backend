package com.RentFlow.controller;

import java.util.List;

import javax.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.RentFlow.dto.request.CreateAnnouncementRequestDTO;
import com.RentFlow.dto.response.AnnouncementResponseDTO;
import com.RentFlow.response.ApiResponse;
import com.RentFlow.service.AnnouncementService;

@RestController
@RequestMapping("/api/admin/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(
            AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AnnouncementResponseDTO>>
            sendAnnouncement(
                    @Valid @RequestBody
                    CreateAnnouncementRequestDTO request) {

        AnnouncementResponseDTO announcement =
                announcementService.sendAnnouncement(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                new ApiResponse<>(
                        true,
                        "Announcement sent successfully",
                        announcement));
    }

    @GetMapping
    public ResponseEntity<
            ApiResponse<List<AnnouncementResponseDTO>>>
            getAnnouncementHistory() {

        List<AnnouncementResponseDTO> announcements =
                announcementService.getAnnouncementHistory();

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Announcement history fetched successfully",
                        announcements));
    }
}