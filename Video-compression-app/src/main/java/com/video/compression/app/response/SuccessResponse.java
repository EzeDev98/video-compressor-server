package com.video.compression.app.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class SuccessResponse {
    private String status;
    private String message;
    private String filePath;
    private long originalFileSize;
    private long compressedSize;
    private double percentage;
}
