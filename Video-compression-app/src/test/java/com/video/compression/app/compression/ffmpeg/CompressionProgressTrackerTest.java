package com.video.compression.app.compression.ffmpeg;

import com.video.compression.app.response.CompressionProgress;
import com.video.compression.app.service.WebSocketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompressionProgressTrackerTest {

    @Mock
    private WebSocketService webSocketService;

    @Mock
    private Process mockProcess;

    private FfmpegTimeCodeParser timeCodeParse;
    private CompressionProgressTracker tracker;

    @BeforeEach
    void setup() {
        timeCodeParse = new FfmpegTimeCodeParser();
        tracker = new CompressionProgressTracker(webSocketService, timeCodeParse);
    }

    private void givenProcessOutput(String ffmpegOutput) {
        InputStream inputStream = new ByteArrayInputStream(ffmpegOutput.getBytes(StandardCharsets.UTF_8));
        when(mockProcess.getInputStream()).thenReturn(inputStream);
    }

    @Test
    void shouldSendProgressUpdateForEachOutTimeLineThenACompletionUpdate() throws InterruptedException {
        givenProcessOutput(
                "out_time=00:00:02.50\n" +
                        "out_time=00:00:05.00\n" +
                        "out_time=00:00:10.00\n"
        );
        AtomicReference<Double> progress = new AtomicReference<>(0.0);

        Thread trackingThread = tracker.trackCompressionProgress(mockProcess, 10.0, progress, "video.mp4", "job-1");
        trackingThread.join();

        ArgumentCaptor<CompressionProgress> captor = ArgumentCaptor.forClass(CompressionProgress.class);
        verify(webSocketService, times(4)).sendProgressUpdate(captor.capture());

        List<CompressionProgress> updates = captor.getAllValues();
        assertEquals(20.0, updates.get(0).getProgress(), 0.01);
        assertEquals(50.0, updates.get(1).getProgress(), 0.01);
        assertEquals(99.9, updates.get(2).getProgress(), 0.01);

        CompressionProgress finalUpdate = updates.get(3);
        assertEquals(100.0, finalUpdate.getProgress());
        assertEquals("Compression complete", finalUpdate.getMessage());
        assertEquals("job-1", finalUpdate.getJobId());
    }

    @Test
    void shouldOnlyReactToLinesStartingWithOutTime() throws InterruptedException {
        givenProcessOutput(
                "frame=100\n" +
                        "fps=30\n" +
                        "out_time=00:00:05.00\n" +
                        "bitrate=1000kbits/s\n"
        );
        AtomicReference<Double> progress = new AtomicReference<>(0.0);

        Thread trackingThread = tracker.trackCompressionProgress(mockProcess, 10.0, progress, "video.mp4", "job-1");
        trackingThread.join();

        verify(webSocketService, times(2)).sendProgressUpdate(any());
    }

    @Test
    void shouldSendOnlyCompletionUpdateWhenNoOutTimeLinesArePresent() throws InterruptedException {
        givenProcessOutput("progress=end\n");
        AtomicReference<Double> progress = new AtomicReference<>(0.0);

        Thread trackingThread = tracker.trackCompressionProgress(mockProcess, 10.0, progress, "video.mp4", "job-1");
        trackingThread.join();

        verify(webSocketService, times(1)).sendProgressUpdate(any());
    }

    @Test
    void shouldLeaveAtomicProgressAtLastComputedPercentageNotAtFinalHundred() throws InterruptedException {
        givenProcessOutput("out_time=00:00:05.00\n");
        AtomicReference<Double> progress = new AtomicReference<>(0.0);

        Thread trackingThread = tracker.trackCompressionProgress(mockProcess, 10.0, progress, "video.mp4", "job-1");
        trackingThread.join();

        assertEquals(50.0, progress.get(), 0.01);
    }
}