package com.RentFlow.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.RentFlow.entity.Announcement;

public interface AnnouncementRepository
        extends JpaRepository<Announcement, Long> {

    List<Announcement> findAllByOrderBySentAtDesc();
}