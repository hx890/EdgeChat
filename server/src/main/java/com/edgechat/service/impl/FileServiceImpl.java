package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.config.EdgechatProperties;
import com.edgechat.dto.FileInfoDto;
import com.edgechat.infra.FileStorage;
import com.edgechat.service.FileDownloadResult;
import com.edgechat.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private static final List<String> BLOCKED_MIME_TYPES = List.of(
            "text/html",
            "application/x-httpd-php",
            "application/x-sh",
            "application/x-msdownload",
            "application/x-msdos-program"
    );

    private final FileStorage fileStorage;
    private final EdgechatProperties edgechatProperties;

    @Override
    public FileInfoDto upload(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiError("文件不能为空");
        }

        if (file.getSize() > edgechatProperties.getMaxFileSize()) {
            throw new ApiError(edgechatProperties.getMaxFileSizeMessage());
        }

        String contentType = file.getContentType();
        if (contentType == null) {
            throw new ApiError("无法识别文件类型");
        }

        String lowerContentType = contentType.toLowerCase();
        if (BLOCKED_MIME_TYPES.contains(lowerContentType)) {
            throw new ApiError("不允许上传此类型的文件");
        }

        List<String> allowedPrefixes = parseAllowedPrefixes();
        boolean allowed = false;
        for (String prefix : allowedPrefixes) {
            if (lowerContentType.startsWith(prefix.toLowerCase())) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            throw new ApiError("不允许上传此类型的文件");
        }

        String originalFilename = file.getOriginalFilename();
        String ext = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        String key = userId + "_" + System.currentTimeMillis() + "-" + UUID.randomUUID() + ext;

        try {
            byte[] data = file.getBytes();
            String cacheControl = "public, max-age=31536000, immutable";
            fileStorage.put(key, data, contentType, cacheControl, originalFilename);
        } catch (Exception e) {
            throw new ApiError("文件上传失败: " + e.getMessage());
        }

        FileInfoDto dto = new FileInfoDto();
        dto.setKey(key);
        dto.setName(originalFilename);
        dto.setType(contentType);
        dto.setSize(file.getSize());
        dto.setUrl("/files/" + encode(key));
        return dto;
    }

    @Override
    public FileDownloadResult download(String key) {
        return fileStorage.get(key);
    }

    private List<String> parseAllowedPrefixes() {
        String raw = edgechatProperties.getAllowedFileTypes();
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return List.of(raw.split(","));
    }

    private String encode(String key) {
        return URLEncoder.encode(key, StandardCharsets.UTF_8);
    }
}
