package com.edgechat.dto.request;

import lombok.Data;

@Data
public class SendFriendRequest {
    private String username;
    private String message;
}
