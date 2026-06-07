package com.edgechat.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SiteSetting {
    private String settingKey;
    private String settingValue;
    private LocalDateTime updatedAt;
}
