package com.edgechat.controller;

import com.edgechat.dto.ApiResponse;
import com.edgechat.dto.SessionDto;
import com.edgechat.dto.request.ChangePasswordRequest;
import com.edgechat.dto.request.LoginRequest;
import com.edgechat.security.AuthUser;
import com.edgechat.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/api/auth/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest request) {
        SessionDto session = authService.login(request);
        return ResponseEntity.ok(Map.of("token", session.getToken(), "session", session));
    }

    @GetMapping("/api/auth/session")
    public ResponseEntity<Map<String, SessionDto>> getSession(
            @AuthenticationPrincipal AuthUser authUser) {
        SessionDto session = authService.getSession(authUser.getUserId() != null ? extractToken(authUser) : null);
        if (session == null) {
            session = buildSessionFromAuthUser(authUser);
        } else {
            session = authService.refreshSession(session);
        }
        return ResponseEntity.ok(Map.of("session", session));
    }

    @PostMapping("/api/auth/logout")
    public ResponseEntity<ApiResponse> logout(@AuthenticationPrincipal AuthUser authUser) {
        String token = extractTokenFromContext();
        authService.logout(token);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @PostMapping("/api/auth/change-password")
    public ResponseEntity<ApiResponse> changePassword(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestBody ChangePasswordRequest request) {
        authService.changePassword(authUser.getUserId(), request);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    private SessionDto buildSessionFromAuthUser(AuthUser authUser) {
        SessionDto dto = new SessionDto();
        dto.setToken(extractTokenFromContext());
        dto.setUserId(authUser.getUserId());
        dto.setUsername(authUser.getUsername());
        dto.setDisplayName(authUser.getDisplayName());
        dto.setAvatarUrl(authUser.getAvatarUrl());
        dto.setIsAdmin(authUser.isAdmin());
        dto.setSessionVersion(authUser.getSessionVersion());
        return dto;
    }

    private String extractToken(AuthUser authUser) {
        return extractTokenFromContext();
    }

    private String extractTokenFromContext() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getCredentials() instanceof String token) {
            return token;
        }
        return "";
    }
}
