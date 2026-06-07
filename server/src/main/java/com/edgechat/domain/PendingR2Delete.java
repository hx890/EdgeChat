package com.edgechat.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PendingR2Delete {
    private String objectKey;
    private Integer retryCount;
    private LocalDateTime nextRetryAt;
    private String lastError;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
