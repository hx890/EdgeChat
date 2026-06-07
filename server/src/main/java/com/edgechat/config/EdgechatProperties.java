package com.edgechat.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "edgechat")
public class EdgechatProperties {
    private String adminUsernames = "admin";
    private int messageRetentionDays = 7;
    private int softDeleteRetentionDays = 60;
    private int gcBatchSize = 500;
    private int gcMaxBatchesPerRun = 20;
    private int r2DeleteMaxRetry = 8;
    private String allowedFileTypes = "image/,audio/";
    private long maxFileSize = 20971520;
    private String uploadDir = System.getProperty("user.home") + "/edgechat-uploads";

    public String getMaxFileSizeLabel() {
        long mb = 1024L * 1024L;
        if (maxFileSize % mb == 0) {
            return (maxFileSize / mb) + "MB";
        }
        return maxFileSize + "B";
    }

    public String getMaxFileSizeMessage() {
        return "文件大小不能超过 " + getMaxFileSizeLabel();
    }
}
