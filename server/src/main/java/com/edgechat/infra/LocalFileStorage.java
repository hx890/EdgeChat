package com.edgechat.infra;

import com.edgechat.config.EdgechatProperties;
import com.edgechat.service.FileDownloadResult;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
@Slf4j
public class LocalFileStorage implements FileStorage {

    private final EdgechatProperties properties;

    private Path root;

    @PostConstruct
    void init() {
        root = Paths.get(properties.getUploadDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
            log.info("File storage root: {}", root);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create upload directory: " + root, e);
        }
    }

    @Override
    public String put(String key, byte[] data, String contentType, String cacheControl, String filename) {
        try {
            Path target = resolve(key);
            Path parent = target.getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            Files.write(target, data, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            Path metaFile = metaPath(target);
            String meta = contentType + "\n" + (cacheControl != null ? cacheControl : "") + "\n" + (filename != null ? filename : "");
            Files.writeString(metaFile, meta, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            return key;
        } catch (IOException e) {
            log.error("Failed to store file: key={}, root={}, target={}", key, root, resolve(key), e);
            throw new RuntimeException("Failed to store file: " + key, e);
        }
    }

    @Override
    public FileDownloadResult get(String key) {
        try {
            Path target = resolve(key);
            if (!Files.exists(target)) {
                return null;
            }
            byte[] body = Files.readAllBytes(target);
            String contentType = "application/octet-stream";
            String cacheControl = "";
            String filename = "";
            Path metaFile = metaPath(target);
            if (Files.exists(metaFile)) {
                String[] parts = Files.readString(metaFile).split("\n", 3);
                if (parts.length > 0 && !parts[0].isBlank()) contentType = parts[0];
                if (parts.length > 1) cacheControl = parts[1];
                if (parts.length > 2) filename = parts[2];
            }
            String etag = HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("MD5").digest(body)
            );
            String lastModified = Files.getLastModifiedTime(target).toInstant().toString();
            return FileDownloadResult.builder()
                    .body(body)
                    .contentType(contentType)
                    .etag(etag)
                    .lastModified(lastModified)
                    .cacheControl(cacheControl)
                    .contentDisposition(filename.isEmpty() ? "" : "inline; filename=\"" + filename + "\"")
                    .filename(filename)
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Failed to read file: " + key, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Path target = resolve(key);
            Files.deleteIfExists(target);
            Files.deleteIfExists(metaPath(target));
        } catch (IOException e) {
            log.warn("Failed to delete file: {} - {}", key, e.getMessage());
        }
    }

    private Path resolve(String key) {
        if (key.contains("..")) {
            throw new IllegalArgumentException("Invalid key: path traversal detected");
        }
        return root.resolve(key);
    }

    private Path metaPath(Path file) {
        return Path.of(file.toString() + ".meta");
    }
}
