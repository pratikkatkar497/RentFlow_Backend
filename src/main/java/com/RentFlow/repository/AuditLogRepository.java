package com.RentFlow.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.RentFlow.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findTop500ByOrderByCreatedAtDesc();
}