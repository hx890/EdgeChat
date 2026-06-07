package com.edgechat.config;

import com.edgechat.ApiError;
import com.edgechat.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final EdgechatProperties edgechatProperties;

    @ExceptionHandler(ApiError.class)
    public ResponseEntity<ApiResponse> handleApiError(ApiError e) {
        return ResponseEntity.status(e.getStatus()).body(ApiResponse.error(e.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException e) {
        return ResponseEntity.badRequest().body(ApiResponse.error(edgechatProperties.getMaxFileSizeMessage()));
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    public ResponseEntity<ApiResponse> handleNotImplemented(UnsupportedOperationException e) {
        return ResponseEntity.status(501).body(ApiResponse.error("接口尚未实现"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse> handleGeneric(Exception e) {
        return ResponseEntity.status(500).body(ApiResponse.error("服务器开小差了"));
    }
}
