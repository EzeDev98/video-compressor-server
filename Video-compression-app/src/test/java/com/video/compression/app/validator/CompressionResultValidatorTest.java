package com.video.compression.app.validator;

import com.video.compression.app.exception.CompressionFailedException;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CompressionResultValidatorTest {

    private final CompressionResultValidator validator = new CompressionResultValidator();

    @Test
    void shouldNotThrowWhenExitCodeIsZeroAndOutputFileExists() throws IOException {
        Path existingFile = Files.createTempFile("compression-result-test", ".mp4");

        try {
            assertDoesNotThrow(() -> validator.validateCompressionResult(existingFile, 0));
        } finally {
            Files.deleteIfExists(existingFile);
        }
    }

    @Test
    void shouldThrowCompressionFailedExceptionWhenExitCodeIsNonZero() throws IOException {
        Path existingFile = Files.createTempFile("compression-result-test", ".mp4");

        try {
            CompressionFailedException exception = assertThrows(CompressionFailedException.class, () -> validator.validateCompressionResult(existingFile, 1));
            assertTrue(exception.getMessage().contains("Exit code: 1"));
        } finally {
            Files.deleteIfExists(existingFile);
        }
    }

    @Test
    void shouldThrowCompressionFailedExceptionWhenOutPutFileDoesNotExist() {
        Path missingFile = Path.of(System.getProperty("java.io.tmpdir"), "definitely-does-not-exist.mp4");
        CompressionFailedException exception = assertThrows(CompressionFailedException.class, ()-> validator.validateCompressionResult(missingFile, 0));
        assertTrue(exception.getMessage().contains("was not created"));
    }
}
