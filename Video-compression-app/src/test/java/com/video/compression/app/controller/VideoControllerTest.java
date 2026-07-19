package com.video.compression.app.controller;

import com.video.compression.app.dto.CompressionSuccessResponse;
import com.video.compression.app.dto.JobStatusResponse;
import com.video.compression.app.enums.CompressionProfile;
import com.video.compression.app.enums.ResponseStatus;
import com.video.compression.app.exception.ActiveJobNotFoundException;
import com.video.compression.app.service.CompressionJobService;
import com.video.compression.app.service.VideoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VideoController.class)
class VideoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VideoService videoService;

    @MockitoBean
    private CompressionJobService jobService;

    private final MockMultipartFile videoFile =
            new MockMultipartFile("file", "video.mp4", "video/mp4", "fake bytes".getBytes());

    @Test
    void shouldReturnCompressionSuccessResponseWhenRequestSucceeds() throws Exception {
        CompressionSuccessResponse response = new CompressionSuccessResponse(ResponseStatus.COMPLETED, "ok", "/out/video.mp4", 1000, 500, 50.0, "/video/download/path");
        when(videoService.compressVideoAsync(any(), eq("video.mp4"), eq("job-1"), eq(CompressionProfile.SMALLER_FILE))).thenReturn(CompletableFuture.completedFuture(response));

        MvcResult mvcResult = mockMvc.perform(multipart("/api/v1/video/compress").file(videoFile)
                        .param("filename", "video.mp4")
                        .param("jobId", "job-1")
                        .param("compressionProfile", "SMALLER_FILE"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.filePath").value("/out/video.mp4"))
                .andExpect(jsonPath("$.compressedSize").value(500));
    }

    @Test
    void shouldReturn400WhenCompressionProfileIsInvalid() throws Exception {
        mockMvc.perform(multipart("/api/v1/video/compress")
                        .file(videoFile)
                        .param("jobId", "job-1")
                        .param("compressionProfile", "ULTRA_MODE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("ERROR"))
                .andExpect(jsonPath("$.message").value("Invalid compressionProfile: ULTRA_MODE"));
    }

    @Test
    void shouldPassNullProfileToServiceWhenNotProvided() throws Exception {
        CompressionSuccessResponse response =
                new CompressionSuccessResponse(ResponseStatus.COMPLETED, "ok", "/out/video.mp4", 1000, 500, 50.0, "/video/download/path");
        when(videoService.compressVideoAsync(any(), any(), any(), eq(null)))
                .thenReturn(CompletableFuture.completedFuture(response));

        MvcResult mvcResult = mockMvc.perform(multipart("/api/v1/video/compress")
                        .file(videoFile)
                        .param("jobId", "job-1"))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk());
    }

    @Test
    void shouldReturn200WithJobStatusWhenCancellationSucceeds() throws Exception {
        JobStatusResponse response = new JobStatusResponse(ResponseStatus.CANCELLED, "Compression job cancelled successfully");
        when(jobService.cancelJob("job-1")).thenReturn(response);

        mockMvc.perform(post("/api/v1/video/cancel/job-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.message").value("Compression job cancelled successfully"));
    }

    @Test
    void shouldReturn404WhenCancellingUnknownJob() throws Exception {
        when(jobService.cancelJob("unknown-job"))
                .thenThrow(new ActiveJobNotFoundException("Job not found or already completed"));

        mockMvc.perform(post("/api/v1/video/cancel/unknown-job"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value("ERROR"))
                .andExpect(jsonPath("$.message").value("Job not found or already completed"));
    }
}