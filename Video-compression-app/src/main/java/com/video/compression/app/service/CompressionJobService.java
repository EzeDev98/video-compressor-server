package com.video.compression.app.service;

import com.video.compression.app.dto.JobStatusResponse;

public interface CompressionJobService {
    JobStatusResponse registerJob(String jobId, Process process);
    JobStatusResponse cancelJob(String jobId);
    void cleanupJob(String jobId);
}