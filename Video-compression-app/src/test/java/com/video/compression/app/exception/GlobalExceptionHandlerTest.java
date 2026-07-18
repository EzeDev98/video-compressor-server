package com.video.compression.app.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExceptionThrowingTestController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @CsvSource({
            "activeJobNotFound,             404",
            "invalidFile,                   400",
            "invalidProfile,                400",
            "insufficientDiskSpace,         500",
            "fileStorage,                   500",
            "videoDurationProbe,            500",
            "compressionFailed,             500",
            "compressionTimeout,            500",
            "compressionInterrupted,        500",
            "compressionProfileNotConfigured, 500",
            "outputDirectory,               500",
            "compressionProcessStart,       500",
            "responseMapping,               500",
            "unknown,                       500"
    })
    void shouldMapEachExceptionToTheCorrectHttpStatus(String exceptionName, int expectedStatus) throws Exception {
        mockMvc.perform(get("/test-exceptions/" + exceptionName))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.status").value("ERROR"));
    }

    @Test
    void shouldReturnGenericMessageForCompressionProfileNotConfiguredRatherThanLeakingInternalDetails() throws Exception {
        mockMvc.perform(get("/test-exceptions/compressionProfileNotConfigured"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Compression profile is not available"));
    }

    @Test
    void shouldPreserveOriginalMessageForOrdinaryDomainExceptions() throws Exception {
        mockMvc.perform(get("/test-exceptions/invalidFile"))
                .andExpect(jsonPath("$.message").value("Invalid file type: text/plain"));
    }

    @Test
    void shouldReturnGenericMessageForTrulyUnexpectedExceptions() throws Exception {
        mockMvc.perform(get("/test-exceptions/unknown"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Unknown error occurred"));
    }
}