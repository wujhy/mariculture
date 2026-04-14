package com.mariculture.api;

import com.mariculture.auth.AuthProfile;
import com.mariculture.auth.AuthService;
import com.mariculture.auth.AuthSession;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "演示账号登录")
    public ApiResponse<AuthSession> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request.username(), request.password()));
    }

    @GetMapping("/me")
    @Operation(summary = "获取当前登录用户")
    public ApiResponse<AuthProfile> me(HttpServletRequest request) {
        return ApiResponse.ok(authService.currentProfile(request));
    }

    public record LoginRequest(
            @NotBlank(message = "请填写用户名")
            String username,
            @NotBlank(message = "请填写密码")
            String password
    ) {
    }
}
