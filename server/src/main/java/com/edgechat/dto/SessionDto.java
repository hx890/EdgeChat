package com.edgechat.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SessionDto {
    private String token;
    private Long userId;
    private String username;
    private String displayName;
    private String avatarUrl;
    private Boolean isAdmin;
    private Integer sessionVersion;
}
