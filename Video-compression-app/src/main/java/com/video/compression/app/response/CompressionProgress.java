package com.video.compression.app.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CompressionProgress {
    private String filename;
    private double progress;
    private String message;
    private String jobId;
    private String downloadUrl;
}
