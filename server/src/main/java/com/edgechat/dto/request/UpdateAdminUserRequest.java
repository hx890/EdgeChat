package com.edgechat.dto.request;

import lombok.Data;

@Data
public class UpdateAdminUserRequest {
    private Boolean isDisabled;
    private String displayName;
}
