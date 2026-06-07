package com.edgechat.service.impl;

import com.edgechat.ApiError;
import com.edgechat.config.EdgechatProperties;
import com.edgechat.infra.FileStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileServiceImplTest {

    @Mock private FileStorage fileStorage;
    @Mock private EdgechatProperties properties;

    private FileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new FileServiceImpl(fileStorage, properties);
    }

    @Test
    void uploadStoresValidImage() {
        when(properties.getMaxFileSize()).thenReturn(20L * 1024 * 1024);
        when(properties.getAllowedFileTypes()).thenReturn("image/,audio/");
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", new byte[]{1, 2, 3});

        var result = service.upload(1L, file);

        assertEquals("avatar.png", result.getName());
        assertEquals("image/png", result.getType());
        assertTrue(result.getKey().startsWith("1_"));
        assertTrue(result.getUrl().startsWith("/files/"));
        verify(fileStorage).put(
                eq(result.getKey()),
                any(byte[].class),
                eq("image/png"),
                eq("public, max-age=31536000, immutable"),
                eq("avatar.png"));
    }

    @Test
    void uploadRejectsOversizedFile() {
        when(properties.getMaxFileSize()).thenReturn(2L);
        when(properties.getMaxFileSizeMessage()).thenReturn("文件大小不能超过 2B");
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", new byte[]{1, 2, 3});

        ApiError error = assertThrows(ApiError.class, () -> service.upload(1L, file));

        assertEquals("文件大小不能超过 2B", error.getMessage());
        verify(fileStorage, never()).put(anyString(), any(), anyString(), anyString(), anyString());
    }

    @Test
    void uploadRejectsBlockedMimeType() {
        when(properties.getMaxFileSize()).thenReturn(20L * 1024 * 1024);
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "attack.html",
                "text/html",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));

        ApiError error = assertThrows(ApiError.class, () -> service.upload(1L, file));

        assertEquals("不允许上传此类型的文件", error.getMessage());
        verify(fileStorage, never()).put(anyString(), any(), anyString(), anyString(), anyString());
    }
}
