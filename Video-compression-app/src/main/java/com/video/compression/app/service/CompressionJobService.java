package com.video.compression.app.service;

import com.video.compression.app.response.SuccessResponse;

public interface CompressionJobService {

    SuccessResponse registerJob(String jobId, Process process);
    SuccessResponse cancelJob(String jobId);
    void cleanupJob(String jobId);
}
