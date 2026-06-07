package com.edgechat.controller;

import com.edgechat.dto.*;
import com.edgechat.dto.request.*;
import com.edgechat.security.AuthUser;
import com.edgechat.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/overview")
    public ResponseEntity<AdminOverviewDto> getOverview() {
        return ResponseEntity.ok(adminService.getOverview());
    }

    @GetMapping("/site-settings")
    public ResponseEntity<Map<String, SiteSettingsDto>> getSiteSettings() {
        return ResponseEntity.ok(Map.of("site", adminService.getSiteSettings()));
    }

    @PatchMapping("/site-settings")
    public ResponseEntity<Map<String, SiteSettingsDto>> updateSiteSettings(
            @RequestBody UpdateSiteSettingsRequest request) {
        return ResponseEntity.ok(Map.of("site", adminService.updateSiteSettings(request)));
    }

    @GetMapping("/register-links")
    public ResponseEntity<Map<String, List<InviteItemDto>>> listRegisterLinks() {
        return ResponseEntity.ok(Map.of("invites", adminService.listRegisterLinks()));
    }

    @PostMapping("/register-links")
    public ResponseEntity<Map<String, InviteItemDto>> createRegisterLink(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestBody CreateInviteRequest request) {
        InviteItemDto result = adminService.createRegisterLink(
                authUser.getUserId(), authUser.getDisplayName(), request);
        return ResponseEntity.ok(Map.of("link", result));
    }

    @DeleteMapping("/register-links/{inviteId}")
    public ResponseEntity<ApiResponse> revokeRegisterLink(@PathVariable Long inviteId) {
        adminService.revokeRegisterLink(inviteId);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @GetMapping("/users")
    public ResponseEntity<Map<String, List<AdminUserItemDto>>> listUsers() {
        return ResponseEntity.ok(Map.of("users", adminService.listUsers()));
    }

    @PostMapping("/users")
    public ResponseEntity<Map<String, Object>> createUser(
            @RequestBody CreateAdminUserRequest request) {
        AdminUserItemDto user = adminService.createUser(request);
        return ResponseEntity.ok(Map.of("user", user));
    }

    @PatchMapping("/users/{userId}")
    public ResponseEntity<ApiResponse> updateUser(
            @PathVariable Long userId,
            @RequestBody UpdateAdminUserRequest request) {
        adminService.updateUser(userId, request);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @PostMapping("/users/{userId}/reset-password")
    public ResponseEntity<ApiResponse> resetPassword(
            @PathVariable Long userId,
            @RequestBody ResetPasswordRequest request) {
        adminService.resetPassword(userId, request);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<ApiResponse> deleteUser(@PathVariable Long userId) {
        adminService.deleteUser(userId);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @GetMapping("/channels")
    public ResponseEntity<Map<String, List<AdminChannelItemDto>>> listChannels() {
        return ResponseEntity.ok(Map.of("channels", adminService.listChannels()));
    }

    @DeleteMapping("/channels/{channelId}")
    public ResponseEntity<ApiResponse> deleteChannel(@PathVariable Long channelId) {
        adminService.deleteChannel(channelId);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @GetMapping("/dms")
    public ResponseEntity<Map<String, List<AdminDmItemDto>>> listDms() {
        return ResponseEntity.ok(Map.of("dms", adminService.listDms()));
    }

    @GetMapping("/messages/search")
    public ResponseEntity<Map<String, List<AdminMessageSearchItemDto>>> searchMessages(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long channelId,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String kind,
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(Map.of("messages", adminService.searchMessages(keyword, channelId, userId, kind, limit)));
    }

    @GetMapping("/rooms/{kind}/{roomId}/messages")
    public ResponseEntity<Map<String, Object>> getRoomMessages(
            @PathVariable String kind,
            @PathVariable Long roomId,
            @RequestParam(required = false) Long before) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
