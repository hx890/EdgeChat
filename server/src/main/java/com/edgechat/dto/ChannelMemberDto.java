package com.edgechat.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChannelMemberDto {
    private Long id;
    private String username;
    private String displayName;
    private String avatarUrl;
    private String role;
    private LocalDateTime joinedAt;
}
