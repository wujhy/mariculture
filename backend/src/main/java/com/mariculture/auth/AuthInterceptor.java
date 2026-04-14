package com.mariculture.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariculture.api.ApiResponse;
import com.mariculture.api.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(AuthService authService, ObjectMapper objectMapper) {
        this.authService = authService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            reject(response, HttpStatus.UNAUTHORIZED, "请先登录");
            return false;
        }

        try {
            AuthenticatedUser user = authService.authenticate(authorization.substring(7).trim());
            request.setAttribute(AuthService.AUTH_USER_REQUEST_ATTRIBUTE, user);
            verifyPermission(handler, user);
            return true;
        } catch (ForbiddenException exception) {
            reject(response, HttpStatus.FORBIDDEN, exception.getMessage());
            return false;
        } catch (RuntimeException exception) {
            reject(response, HttpStatus.UNAUTHORIZED, exception.getMessage());
            return false;
        }
    }

    private void verifyPermission(Object handler, AuthenticatedUser user) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return;
        }

        RequiresPermission requiresPermission = handlerMethod.getMethodAnnotation(RequiresPermission.class);
        if (requiresPermission == null) {
            requiresPermission = handlerMethod.getBeanType().getAnnotation(RequiresPermission.class);
        }
        if (requiresPermission == null) {
            return;
        }

        boolean allowed = Arrays.stream(requiresPermission.value())
                .anyMatch(user::hasPermission);
        if (!allowed) {
            throw new ForbiddenException("当前账号没有对应操作权限");
        }
    }

    private void reject(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(message));
    }
}
