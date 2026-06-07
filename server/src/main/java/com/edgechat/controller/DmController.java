package com.edgechat.controller;

import com.edgechat.dto.DmItemDto;
import com.edgechat.dto.request.OpenDmRequest;
import com.edgechat.security.AuthUser;
import com.edgechat.service.DmService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class DmController {

    private final DmService dmService;

    @GetMapping("/api/dm")
    public ResponseEntity<Map<String, List<DmItemDto>>> listDms(
            @AuthenticationPrincipal AuthUser authUser) {
        List<DmItemDto> dms = dmService.listDms(authUser.getUserId());
        return ResponseEntity.ok(Map.of("dms", dms));
    }

    @PostMapping("/api/dm/open")
    public ResponseEntity<Map<String, DmItemDto>> openDm(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestBody OpenDmRequest request) {
        DmItemDto dm = dmService.openDm(authUser.getUserId(), request);
        return ResponseEntity.ok(Map.of("dm", dm));
    }
}
