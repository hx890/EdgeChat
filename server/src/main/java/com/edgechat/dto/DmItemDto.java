package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class DmItemDto {
    private Long id;
    private String kind;
    private String name;
    private LocalDateTime lastMessageAt;
    private UserBriefDto otherUser;
}
