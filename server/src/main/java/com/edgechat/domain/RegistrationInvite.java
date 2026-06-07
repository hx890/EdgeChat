package com.edgechat.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class RegistrationInvite {
    private Long id;
    private String token;
    private String note;
    private Long createdBy;
    private Long consumedByUserId;
    private LocalDateTime createdAt;
    private LocalDateTime consumedAt;
    private LocalDateTime deletedAt;
}
