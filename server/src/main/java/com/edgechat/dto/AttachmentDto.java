package com.edgechat.dto;

import lombok.Data;

@Data
public class AttachmentDto {
    private String key;
    private String name;
    private String type;
    private Long size;
    private String url;
}
