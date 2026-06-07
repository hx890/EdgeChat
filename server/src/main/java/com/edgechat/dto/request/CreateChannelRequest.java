package com.edgechat.dto.request;

import lombok.Data;
import java.util.List;

@Data
public class CreateChannelRequest {
    private String name;
    private String description;
    private String kind = "public";
    private List<Long> memberUserIds;
    private List<Long> userIds;
}
