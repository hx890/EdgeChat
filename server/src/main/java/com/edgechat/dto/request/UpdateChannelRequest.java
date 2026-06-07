package com.edgechat.dto.request;

import lombok.Data;

@Data
public class UpdateChannelRequest {
    private String name;
    private String description;
    private String avatarKey;
}
