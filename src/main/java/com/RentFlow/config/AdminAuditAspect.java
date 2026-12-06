
package com.RentFlow.config;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.RentFlow.service.AuditLogService;

@Aspect
@Component
public class AdminAuditAspect {

    private final AuditLogService auditLogService;
    private final HttpServletRequest request;
    private final HttpServletResponse response;

    public AdminAuditAspect(
            AuditLogService auditLogService,
            HttpServletRequest request,
            HttpServletResponse response) {
        this.auditLogService = auditLogService;
        this.request = request;
        this.response = response;
    }

    @Around("execution(* com.RentFlow.controller..*(..))")
    public Object auditControllerRequests(ProceedingJoinPoint joinPoint)
            throws Throwable {

        String uri = request.getRequestURI();

        // Prevent audit-log requests from generating more audit logs.
        if (uri == null
                || uri.startsWith("/api/admin/audit-logs")) {
            return joinPoint.proceed();
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = null;
        String role = null;

        if (authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {

            email = authentication.getName();

            for (GrantedAuthority authority : authentication.getAuthorities()) {
                String grantedRole = authority.getAuthority();

                if (grantedRole != null && grantedRole.startsWith("ROLE_")) {
                    role = grantedRole.substring("ROLE_".length());
                    break;
                }

                if (grantedRole != null
                        && ("SUPER_ADMIN".equals(grantedRole)
                        || "OWNER".equals(grantedRole)
                        || "MANAGER".equals(grantedRole)
                        || "TENANT".equals(grantedRole))) {
                    role = grantedRole;
                    break;
                }
            }
        }

        String action = joinPoint.getSignature().getName();
        String method = request.getMethod();

        if (!"POST".equalsIgnoreCase(method)
                && !"PUT".equalsIgnoreCase(method)
                && !"PATCH".equalsIgnoreCase(method)
                && !"DELETE".equalsIgnoreCase(method)) {
            return joinPoint.proceed();
        }
        try {
            Object result = joinPoint.proceed();

            int statusCode = response.getStatus();

            if (result instanceof ResponseEntity<?>) {
                statusCode =
                        ((ResponseEntity<?>) result).getStatusCodeValue();
            }

            boolean successful = statusCode < 400;

            safeRecord(
                    email,
                    role,
                    action,
                    uri,
                    method,
                    successful,
                    successful
                            ? "Controller request completed"
                            : "Controller request returned an error status"
            );

            return result;

        } catch (Throwable exception) {

            safeRecord(
                    email,
                    role,
                    action,
                    uri,
                    method,
                    false,
                    "Request failed: "
                            + exception.getClass().getSimpleName()
            );

            throw exception;
        }
    }

    private void safeRecord(
            String email,
            String role,
            String action,
            String uri,
            String method,
            boolean successful,
            String details) {

        try {
            auditLogService.record(
                    email,
                    role,
                    action,
                    uri,
                    method,
                    successful,
                    details
            );
        } catch (RuntimeException exception) {
            // Do not hide the original controller result.
            // Add proper server-side error logging if needed.
        }
    }
}
