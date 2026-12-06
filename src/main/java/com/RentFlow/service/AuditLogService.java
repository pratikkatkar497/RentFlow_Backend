package com.RentFlow.service;

import java.util.List;

import com.RentFlow.entity.AuditLog;

public interface AuditLogService {

    void record(
        String actorEmail,
        String actorRole,
        String action,
        String endpoint,
        String httpMethod,
        boolean successful,
        String details
    );

    List<AuditLog> getRecentLogs();
}