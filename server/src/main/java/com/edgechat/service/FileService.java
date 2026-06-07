package com.edgechat.service;

import com.edgechat.dto.FileInfoDto;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {
    FileInfoDto upload(Long userId, MultipartFile file);
    FileDownloadResult download(String key);
}
