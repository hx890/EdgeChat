package com.edgechat.dto;

import lombok.Data;

@Data
public class RoomInfoDto {
    private Long id;
    private String name;
    private String description;
    private String avatarKey;
    private String avatarUrl;
    private String kind;
    private String myRole;
    private Boolean canManage;
}
