package com.edgechat.infra;

import com.edgechat.service.FileDownloadResult;

public interface FileStorage {
    String put(String key, byte[] data, String contentType, String cacheControl, String filename);
    FileDownloadResult get(String key);
    void delete(String key);
}
