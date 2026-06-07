package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChannelItemDto {
    private Long id;
    private String name;
    private String description;
    private String avatarKey;
    private String avatarUrl;
    private String kind;
    private String ownerDisplayName;
    private Boolean isMember;
    private String myRole;
    private Boolean canManage;
    private Integer memberCount;
    private LocalDateTime lastMessageAt;
}
