package com.video.compression.app.service.impl;

import com.video.compression.app.constant.CompressionMessages;
import com.video.compression.app.dto.JobStatusResponse;
import com.video.compression.app.enums.ResponseStatus;
import com.video.compression.app.exception.ActiveJobNotFoundException;
import com.video.compression.app.response.CompressionProgress;
import com.video.compression.app.service.CompressionJobService;
import com.video.compression.app.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CompressionJobServiceImpl implements CompressionJobService {
    private static final Logger log = LoggerFactory.getLogger(CompressionJobServiceImpl.class);

    private final Map<String, Process> activeJobs = new ConcurrentHashMap<>();
    private final WebSocketService webSocketService;

    public CompressionJobServiceImpl(WebSocketService webSocketService) {
        this.webSocketService = webSocketService;
    }

    @Override
    public JobStatusResponse registerJob(String jobId, Process process) {
        activeJobs.put(jobId, process);
        return new JobStatusResponse(ResponseStatus.REGISTERED, "Job with ID " + jobId + " " + CompressionMessages.JOB_REGISTERED_SUFFIX);
    }

    @Override
    public JobStatusResponse cancelJob(String jobId) {
        Process process = activeJobs.get(jobId);
        if (process == null) {
            throw new ActiveJobNotFoundException(CompressionMessages.JOB_NOT_FOUND);
        }

        process.destroyForcibly();
        activeJobs.remove(jobId);

        CompressionProgress progressUpdate = new CompressionProgress(CompressionMessages.SYSTEM_FILENAME, 0, CompressionMessages.COMPRESSION_CANCELLED, jobId, null);
        webSocketService.sendProgressUpdate(progressUpdate);
        return new JobStatusResponse(ResponseStatus.CANCELLED, CompressionMessages.JOB_CANCELLED_SUCCESSFULLY);
    }

    @Override
    public void cleanupJob(String jobId) {
        activeJobs.remove(jobId);
    }
}