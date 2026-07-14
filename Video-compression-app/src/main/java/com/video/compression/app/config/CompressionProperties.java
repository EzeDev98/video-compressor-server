package com.video.compression.app.config;

import com.video.compression.app.enums.CompressionProfile;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "compression")
public class CompressionProperties {

    @NotBlank
    private String outputFolder;

    @Min(0)
    private int threads;

    @Positive
    private int timeoutMinutes;

    @Positive
    private long maxFileSizeBytes;

    @NotNull
    private CompressionProfile defaultProfile;

    public String getOutputFolder() {
        return outputFolder;
    }

    public void setOutputFolder(String outputFolder) {
        this.outputFolder = outputFolder;
    }

    public int getThreads() {
        return threads;
    }

    public void setThreads(int threads) {
        this.threads = threads;
    }

    public int getTimeoutMinutes() {
        return timeoutMinutes;
    }

    public void setTimeoutMinutes(int timeoutMinutes) {
        this.timeoutMinutes = timeoutMinutes;
    }

    public long getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }

    public void setMaxFileSizeBytes(long maxFileSizeBytes) {
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public CompressionProfile getDefaultProfile() {
        return defaultProfile;
    }

    public void setDefaultProfile(CompressionProfile defaultProfile) {
        this.defaultProfile = defaultProfile;
    }
}