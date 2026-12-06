package com.RentFlow.service.Impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.RentFlow.entity.AuditLog;
import com.RentFlow.enums.AuditOutcome;
import com.RentFlow.repository.AuditLogRepository;
import com.RentFlow.service.AuditLogService;

@Service
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional
    public void record(
            String actorEmail,
            String actorRole,
            String action,
            String endpoint,
            String httpMethod,
            boolean successful,
            String details) {

        AuditLog log = new AuditLog();
        log.setActorEmail(limit(actorEmail, 100));
        log.setActorRole(limit(actorRole, 30));
        log.setAction(limit(action, 20));
        log.setEndpoint(limit(endpoint, 255));
        log.setHttpMethod(limit(httpMethod, 10));
        log.setOutcome(successful ? AuditOutcome.SUCCESS : AuditOutcome.FAILURE);
        log.setDetails(limit(details, 1000));

        auditLogRepository.save(log);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> getRecentLogs() {
        return auditLogRepository.findTop500ByOrderByCreatedAtDesc();
    }

    private String limit(String value, int maxLength) {
        if (value == null) {
            return null;
        }

        return value.length() <= maxLength
                ? value
                : value.substring(0, maxLength);
    }
}