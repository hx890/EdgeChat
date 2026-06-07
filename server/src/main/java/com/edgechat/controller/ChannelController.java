package com.edgechat.controller;

import com.edgechat.dto.*;
import com.edgechat.dto.request.CreateChannelRequest;
import com.edgechat.dto.request.InviteMembersRequest;
import com.edgechat.dto.request.UpdateChannelRequest;
import com.edgechat.security.AuthUser;
import com.edgechat.service.ChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ChannelController {

    private final ChannelService channelService;

    @GetMapping("/api/channels")
    public ResponseEntity<ChannelsResponseDto> listChannels(
            @AuthenticationPrincipal AuthUser authUser) {
        ChannelsResponseDto data = channelService.listChannels(authUser.getUserId(), authUser.isAdmin());
        return ResponseEntity.ok(data);
    }

    @PostMapping("/api/channels")
    public ResponseEntity<Map<String, ChannelItemDto>> createChannel(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestBody CreateChannelRequest request) {
        ChannelItemDto channel = channelService.createChannel(authUser.getUserId(), authUser.isAdmin(), authUser.getDisplayName(), request);
        return ResponseEntity.ok(Map.of("channel", channel));
    }

    @PostMapping("/api/channels/{channelId}/join")
    public ResponseEntity<ApiResponse> joinChannel(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long channelId) {
        channelService.joinChannel(authUser.getUserId(), channelId);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @GetMapping("/api/channels/{channelId}/members")
    public ResponseEntity<ChannelMembersResponseDto> getChannelMembers(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long channelId) {
        ChannelMembersResponseDto data = channelService.getChannelMembers(authUser.getUserId(), authUser.isAdmin(), channelId);
        return ResponseEntity.ok(data);
    }

    @PatchMapping("/api/channels/{channelId}")
    public ResponseEntity<Map<String, Object>> updateChannel(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long channelId,
            @RequestBody UpdateChannelRequest request) {
        ChannelItemDto channel = channelService.updateChannel(authUser.getUserId(), authUser.isAdmin(), channelId, request);
        return ResponseEntity.ok(Map.of("channel", channel));
    }

    @PostMapping("/api/channels/{channelId}/invite")
    public ResponseEntity<Map<String, Object>> inviteMembers(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long channelId,
            @RequestBody InviteMembersRequest request) {
        List<ChannelMemberDto> members = channelService.inviteMembers(authUser.getUserId(), authUser.isAdmin(), channelId, request);
        return ResponseEntity.ok(Map.of("ok", true, "members", members));
    }

    @DeleteMapping("/api/channels/{channelId}/members/{userId}")
    public ResponseEntity<Map<String, Object>> removeMember(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long channelId,
            @PathVariable Long userId) {
        List<ChannelMemberDto> members = channelService.removeMember(authUser.getUserId(), authUser.isAdmin(), channelId, userId);
        return ResponseEntity.ok(Map.of("ok", true, "members", members));
    }

    @PatchMapping("/api/channels/{channelId}/members/{userId}/role")
    public ResponseEntity<ApiResponse> updateMemberRole(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long channelId,
            @PathVariable Long userId,
            @RequestBody Map<String, String> body) {
        channelService.updateMemberRole(authUser.getUserId(), authUser.isAdmin(), channelId, userId, body.get("role"));
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @DeleteMapping("/api/channels/{channelId}")
    public ResponseEntity<ApiResponse> deleteChannel(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long channelId) {
        channelService.deleteChannel(authUser.getUserId(), authUser.isAdmin(), channelId);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
