package com.edgechat.dto;

import lombok.Data;

@Data
public class UserBriefDto {
    private Long id;
    private String username;
    private String displayName;
    private String avatarUrl;
}
