package com.edgechat.controller;

import com.edgechat.dto.ApiResponse;
import com.edgechat.dto.FriendRequestDto;
import com.edgechat.dto.request.SendFriendRequest;
import com.edgechat.security.AuthUser;
import com.edgechat.service.FriendService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class FriendController {

    private final FriendService friendService;

    @PostMapping("/api/friends/request")
    public ResponseEntity<Map<String, FriendRequestDto>> sendRequest(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestBody SendFriendRequest request) {
        FriendRequestDto dto = friendService.sendRequest(
                authUser.getUserId(), request.getUsername(), request.getMessage());
        return ResponseEntity.ok(Map.of("request", dto));
    }

    @PostMapping("/api/friends/request/{requestId}/accept")
    public ResponseEntity<Map<String, FriendRequestDto>> acceptRequest(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long requestId) {
        FriendRequestDto dto = friendService.acceptRequest(requestId, authUser.getUserId());
        return ResponseEntity.ok(Map.of("request", dto));
    }

    @PostMapping("/api/friends/request/{requestId}/reject")
    public ResponseEntity<Map<String, FriendRequestDto>> rejectRequest(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long requestId) {
        FriendRequestDto dto = friendService.rejectRequest(requestId, authUser.getUserId());
        return ResponseEntity.ok(Map.of("request", dto));
    }

    @GetMapping("/api/friends/incoming")
    public ResponseEntity<Map<String, List<FriendRequestDto>>> listIncoming(
            @AuthenticationPrincipal AuthUser authUser) {
        List<FriendRequestDto> list = friendService.listIncoming(authUser.getUserId());
        return ResponseEntity.ok(Map.of("requests", list));
    }

    @GetMapping("/api/friends/outgoing")
    public ResponseEntity<Map<String, List<FriendRequestDto>>> listOutgoing(
            @AuthenticationPrincipal AuthUser authUser) {
        List<FriendRequestDto> list = friendService.listOutgoing(authUser.getUserId());
        return ResponseEntity.ok(Map.of("requests", list));
    }

    @GetMapping("/api/friends")
    public ResponseEntity<Map<String, List<FriendRequestDto>>> listFriends(
            @AuthenticationPrincipal AuthUser authUser) {
        List<FriendRequestDto> list = friendService.listFriends(authUser.getUserId());
        return ResponseEntity.ok(Map.of("friends", list));
    }

    @DeleteMapping("/api/friends/{userId}")
    public ResponseEntity<ApiResponse> deleteFriend(
            @AuthenticationPrincipal AuthUser authUser,
            @PathVariable Long userId) {
        friendService.deleteFriend(authUser.getUserId(), userId);
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
