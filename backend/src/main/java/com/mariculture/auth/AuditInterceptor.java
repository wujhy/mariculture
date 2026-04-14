package com.mariculture.auth;

import com.mariculture.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuditInterceptor implements HandlerInterceptor {

    private final AuditLogService auditLogService;

    public AuditInterceptor(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return;
        }

        AuditAction auditAction = handlerMethod.getMethodAnnotation(AuditAction.class);
        if (auditAction == null) {
            return;
        }

        Object value = request.getAttribute(AuthService.AUTH_USER_REQUEST_ATTRIBUTE);
        if (!(value instanceof AuthenticatedUser user)) {
            return;
        }

        auditLogService.record(
                user,
                auditAction.value(),
                request.getMethod(),
                request.getRequestURI(),
                response.getStatus(),
                ex == null ? null : ex.getMessage()
        );
    }
}
