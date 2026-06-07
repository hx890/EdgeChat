package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AdminChannelItemDto {
    private Long id;
    private String name;
    private String description;
    private String avatarKey;
    private String avatarUrl;
    private String kind;
    private LocalDateTime createdAt;
    private String ownerDisplayName;
    private Integer memberCount;
    private Integer messageCount;
}
