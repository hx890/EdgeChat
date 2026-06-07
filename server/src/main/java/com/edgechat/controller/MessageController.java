package com.edgechat.controller;

import com.edgechat.dto.MessagesResponseDto;
import com.edgechat.security.AuthUser;
import com.edgechat.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @GetMapping("/api/messages")
    public ResponseEntity<MessagesResponseDto> getMessages(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestParam String kind,
            @RequestParam Long roomId,
            @RequestParam(required = false) Long before,
            @RequestParam(defaultValue = "30") int limit) {
        MessagesResponseDto data = messageService.listMessages(authUser.getUserId(), authUser.isAdmin(), kind, roomId, before, limit);
        return ResponseEntity.ok(data);
    }
}
