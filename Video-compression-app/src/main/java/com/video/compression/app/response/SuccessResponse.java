package com.video.compression.app.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SuccessResponse {
    private String status;
    private String message;
    private String filePath;
    private long originalFileSize;
    private long compressedSize;
    private double percentage;

    public SuccessResponse(String status, String message) {
        this.status = status;
        this.message = message;
    }

    public SuccessResponse(String status, String message, String filePath, long originalFileSize, long compressedSize, double percentage) {
        this.status = status;
        this.message = message;
        this.filePath = filePath;
        this.originalFileSize = originalFileSize;
        this.compressedSize = compressedSize;
        this.percentage = percentage;
    }
}


