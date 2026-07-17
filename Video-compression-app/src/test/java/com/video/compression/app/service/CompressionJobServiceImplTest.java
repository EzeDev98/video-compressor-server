package com.video.compression.app.service;

import com.video.compression.app.dto.JobStatusResponse;

import com.video.compression.app.enums.ResponseStatus;
import com.video.compression.app.exception.ActiveJobNotFoundException;
import com.video.compression.app.response.CompressionProgress;
import com.video.compression.app.service.impl.CompressionJobServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class CompressionJobServiceImplTest {

    @Mock
    private WebSocketService webSocketService;

    @Mock
    private Process mockProcess;

    private CompressionJobServiceImpl jobService;

    @BeforeEach
    void setUp() {
        jobService = new CompressionJobServiceImpl(webSocketService);
    }

    @Test
    void shouldRegisterJobSuccessfully() {
        JobStatusResponse response = jobService.registerJob("job-1", mockProcess);

        assertEquals(ResponseStatus.REGISTERED, response.getStatus());
        assertTrue(response.getMessage().contains("job-1"));
    }

    @Test
    void shouldCancelJobSuccessfullyWhenJobExists() {
        jobService.registerJob("job-1", mockProcess);

        JobStatusResponse response = jobService.cancelJob("job-1");

        assertEquals(ResponseStatus.CANCELLED, response.getStatus());
        verify(mockProcess).destroyForcibly();
        verify(webSocketService).sendProgressUpdate(any(CompressionProgress.class));
    }

    @Test
    void shouldThrowActiveJobNotFoundExceptionWhenCancellingUnknownJob() {
        assertThrows(ActiveJobNotFoundException.class, () -> jobService.cancelJob("unknown-job"));

        verifyNoInteractions(webSocketService);
    }

    @Test
    void shouldNotAllowCancellingTheSameJobTwice() {
        jobService.registerJob("job-1", mockProcess);
        jobService.cancelJob("job-1");

        assertThrows(ActiveJobNotFoundException.class, () -> jobService.cancelJob("job-1"));
        verify(webSocketService, never()).sendProgressUpdate(any());
    }

    @Test
    void shouldRemoveJobFromActiveJobsWhenCleanedUp() {
        jobService.registerJob("job-1", mockProcess);

        jobService.cleanupJob("job-1");

        assertThrows(ActiveJobNotFoundException.class, () -> jobService.cancelJob("job-1"));
    }

    @Test
    void shouldSendProgressUpdateWithCorrectJobIdAndMessageWhenCancelled() {
        jobService.registerJob("job-42", mockProcess);

        jobService.cancelJob("job-42");

        ArgumentCaptor<CompressionProgress> captor = ArgumentCaptor.forClass(CompressionProgress.class);
        verify(webSocketService).sendProgressUpdate(captor.capture());

        CompressionProgress sentProgress = captor.getValue();
        assertEquals("job-42", sentProgress.getJobId());
        assertEquals("Compression cancelled", sentProgress.getMessage());
    }
}