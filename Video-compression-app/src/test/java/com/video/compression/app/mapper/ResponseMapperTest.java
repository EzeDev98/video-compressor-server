package com.video.compression.app.mapper;

import com.video.compression.app.dto.CompressionSuccessResponse;
import com.video.compression.app.enums.ResponseStatus;
import com.video.compression.app.exception.ResponseMappingException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ResponseMapperTest {

    private final ResponseMapper responseMapper = new ResponseMapper();

    @Test
    void shouldBuildSuccessResponseWithCorrectSizesAndStatus(@TempDir Path tempDir) throws IOException {
        Path inputPath = tempDir.resolve("original.mp4");
        Path outputPath = tempDir.resolve("compressed.mp4");
        Files.write(inputPath, new byte[1000]);
        Files.write(outputPath, new byte[400]);

        CompressionSuccessResponse response = responseMapper.createSuccessResponse(inputPath, outputPath);

        assertEquals(ResponseStatus.COMPLETED, response.getStatus());
        assertEquals(1000L, response.getOriginalFileSize());
        assertEquals(400L, response.getCompressedSize());
        assertEquals(outputPath.toString(), response.getFilePath());
    }

    @Test
    void shouldCalculateActualPercentageBasedOnRealFileSizes() throws IOException {

        Path tempDir = Files.createTempDirectory("response-mapper-test");
        Path inputPath = tempDir.resolve("original.mp4");
        Path outputPath = tempDir.resolve("compressed.mp4");
        Files.write(inputPath, new byte[1000]);
        Files.write(outputPath, new byte[900]);

        try {
            CompressionSuccessResponse response = responseMapper.createSuccessResponse(inputPath, outputPath);

            assertEquals(10.0, response.getPercentage(), 0.01);
        } finally {
            Files.deleteIfExists(inputPath);
            Files.deleteIfExists(outputPath);
            Files.deleteIfExists(tempDir);
        }
    }

    @Test
    void shouldThrowResponseMappingExceptionWhenInputFileDoesNotExist(@TempDir Path tempDir) {
        Path missingInput = tempDir.resolve("does-not-exist.mp4");
        Path outputPath = tempDir.resolve("compressed.mp4");

        assertThrows(
                ResponseMappingException.class,
                () -> responseMapper.createSuccessResponse(missingInput, outputPath)
        );
    }

    @Test
    void shouldThrowResponseMappingExceptionWhenOutputFileDoesNotExist(@TempDir Path tempDir) throws IOException {
        Path inputPath = tempDir.resolve("original.mp4");
        Files.write(inputPath, new byte[1000]);
        Path missingOutput = tempDir.resolve("does-not-exist.mp4");

        assertThrows(
                ResponseMappingException.class,
                () -> responseMapper.createSuccessResponse(inputPath, missingOutput)
        );
    }
}