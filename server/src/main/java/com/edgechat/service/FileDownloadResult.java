package com.edgechat.service;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileDownloadResult {
    private byte[] body;
    private String contentType;
    private String etag;
    private String lastModified;
    private String cacheControl;
    private String contentDisposition;
    private String filename;
}
