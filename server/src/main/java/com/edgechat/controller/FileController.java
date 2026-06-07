package com.edgechat.controller;

import com.edgechat.dto.FileInfoDto;
import com.edgechat.security.AuthUser;
import com.edgechat.service.FileDownloadResult;
import com.edgechat.service.FileService;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/api/upload")
    public ResponseEntity<Map<String, FileInfoDto>> upload(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestParam("file") MultipartFile file) {
        FileInfoDto result = fileService.upload(authUser.getUserId(), file);
        return ResponseEntity.ok(Map.of("file", result));
    }

    @GetMapping("/files/**")
    public ResponseEntity<byte[]> download(HttpServletRequest request,
                                           @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch) {
        String key = request.getRequestURI().substring("/files/".length());
        key = java.net.URLDecoder.decode(key, java.nio.charset.StandardCharsets.UTF_8);
        FileDownloadResult result = fileService.download(key);

        if (result == null) {
            return ResponseEntity.notFound().build();
        }

        if (ifNoneMatch != null && ifNoneMatch.equals(result.getEtag())) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).build();
        }

        HttpHeaders headers = new HttpHeaders();
        if (result.getContentType() != null) {
            headers.setContentType(MediaType.parseMediaType(result.getContentType()));
        }
        if (result.getCacheControl() != null && !result.getCacheControl().isBlank()) {
            headers.set(HttpHeaders.CACHE_CONTROL, result.getCacheControl());
        }
        if (result.getEtag() != null) {
            headers.setETag(result.getEtag());
        }
        if (result.getLastModified() != null) {
            headers.set(HttpHeaders.LAST_MODIFIED, result.getLastModified());
        }
        if (result.getContentDisposition() != null) {
            headers.set(HttpHeaders.CONTENT_DISPOSITION, result.getContentDisposition());
        }

        return new ResponseEntity<>(result.getBody(), headers, HttpStatus.OK);
    }
}
