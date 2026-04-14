package com.mariculture.auth;

import com.mariculture.api.UnauthorizedException;
import com.mariculture.config.AppAuthProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AuthService {

    public static final String AUTH_USER_REQUEST_ATTRIBUTE = AuthenticatedUser.class.getName();

    private final TokenService tokenService;
    private final Map<String, AppAuthProperties.User> usersByUsername;

    public AuthService(AppAuthProperties authProperties, TokenService tokenService) {
        this.tokenService = tokenService;
        List<AppAuthProperties.User> users = authProperties.getUsers();
        if (users == null || users.isEmpty()) {
            throw new IllegalStateException("No demo auth users configured");
        }
        this.usersByUsername = users.stream()
                .collect(Collectors.toUnmodifiableMap(
                        user -> normalizeUsername(user.getUsername()),
                        Function.identity(),
                        (left, right) -> left
                ));
    }

    public AuthSession login(String username, String password) {
        AppAuthProperties.User user = usersByUsername.get(normalizeUsername(username));
        if (user == null || !user.getPassword().equals(password)) {
            throw new UnauthorizedException("用户名或密码错误");
        }
        return tokenService.issueSession(user);
    }

    public AuthenticatedUser authenticate(String token) {
        return tokenService.parse(token);
    }

    public AuthProfile currentProfile(HttpServletRequest request) {
        return currentUser(request).profile();
    }

    public AuthenticatedUser currentUser(HttpServletRequest request) {
        Object value = request.getAttribute(AUTH_USER_REQUEST_ATTRIBUTE);
        if (value instanceof AuthenticatedUser authenticatedUser) {
            return authenticatedUser;
        }
        throw new UnauthorizedException("当前未登录");
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
