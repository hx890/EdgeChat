package com.edgechat.controller;

import com.edgechat.dto.*;
import com.edgechat.dto.request.UpdateProfileRequest;
import com.edgechat.security.AuthUser;
import com.edgechat.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PatchMapping("/api/me/profile")
    public ResponseEntity<Map<String, SessionDto>> updateProfile(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestBody UpdateProfileRequest request) {
        SessionDto session = userService.updateProfile(authUser.getUserId(), request);
        return ResponseEntity.ok(Map.of("session", session));
    }

    @GetMapping("/api/users")
    public ResponseEntity<Map<String, List<UserBriefDto>>> getUsers(
            @AuthenticationPrincipal AuthUser authUser) {
        List<UserBriefDto> users = userService.getActiveUsers(authUser.getUserId());
        return ResponseEntity.ok(Map.of("users", users));
    }

    @GetMapping("/api/bootstrap")
    public ResponseEntity<BootstrapDto> getBootstrap(
            @AuthenticationPrincipal AuthUser authUser) {
        BootstrapDto data = userService.getBootstrap(authUser.getUserId(), authUser.isAdmin());
        return ResponseEntity.ok(data);
    }
}
