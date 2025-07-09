package com.video.compression.app.service.impl;

import com.video.compression.app.exception.ActiveJobNotFoundException;
import com.video.compression.app.response.CompressionProgress;
import com.video.compression.app.response.SuccessResponse;

import com.video.compression.app.service.CompressionJobService;
import com.video.compression.app.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CompressionJobServiceImpl implements CompressionJobService {
    private static final Logger logger = LoggerFactory.getLogger(CompressionJobServiceImpl.class);

    private final Map<String, Process> activeJobs = new ConcurrentHashMap<>();
    private final WebSocketService webSocketService;

    public CompressionJobServiceImpl(WebSocketService webSocketService) {
        this.webSocketService = webSocketService;
    }

    @Override
    public SuccessResponse registerJob(String jobId, Process process) {
        activeJobs.put(jobId, process);
        return new SuccessResponse("Registered", "Job with ID " +
                jobId + " registered successfully");
    }

    @Override
    public SuccessResponse cancelJob(String jobId) {
        Process process = activeJobs.get(jobId);
        if (process == null) {
            throw new ActiveJobNotFoundException("Job not found or already completed", HttpStatus.NOT_FOUND);
        }

        process.destroyForcibly();
        logger.info("Job with ID " + jobId + " successfully destroyed");

        activeJobs.remove(jobId);

        CompressionProgress progressUpdate = new CompressionProgress
                ("SYSTEM", 0, "Compression cancelled", jobId);
        webSocketService.sendProgressUpdate(progressUpdate);
        return new SuccessResponse("Cancelled", "Compression job cancelled successfully");
    }

    @Override
    public void cleanupJob(String jobId) {
        activeJobs.remove(jobId);
    }
}
