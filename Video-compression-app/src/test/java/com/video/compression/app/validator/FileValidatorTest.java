package com.video.compression.app.validator;

import com.video.compression.app.config.CompressionProperties;
import com.video.compression.app.exception.InvalidFileException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FileValidatorTest {

    private CompressionProperties compressionProperties;
    private FileValidator fileValidator;

    @BeforeEach
    void setup() {
        compressionProperties = new CompressionProperties();
        compressionProperties.setMaxFileSizeBytes(5_000_000L);
        fileValidator = new FileValidator(compressionProperties);
    }

    @Test
    void shouldNotThrowWhenFileIsValidVideoWithinSizeLimit() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getContentType()).thenReturn("video/mp4");
        when(file.getSize()).thenReturn(1_000_000L);

        assertDoesNotThrow(() -> fileValidator.validateInputFile(file));
    }

    @Test
    void shouldAcceptAnyContentTypeStartingWithVideo() {

        MultipartFile file = mock(MultipartFile.class);
        when(file.getContentType()).thenReturn("video/webm");
        when(file.getSize()).thenReturn(1_000_000L);

        assertDoesNotThrow(() -> fileValidator.validateInputFile(file));
    }

    @Test
    void shouldThrowWhenContentTypeIsNull() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getContentType()).thenReturn(null);

        assertThrows(InvalidFileException.class, () -> fileValidator.validateInputFile(file));
    }

    @Test
    void shouldThrowWhenContentTypeIsNotVideo() {

        MultipartFile file = mock(MultipartFile.class);
        when(file.getContentType()).thenReturn("image/png");

        assertThrows(InvalidFileException.class, () -> fileValidator.validateInputFile(file));
    }

    @Test
    void shouldThrowWhenFileSizeExceedsMaxLimit() {

        MultipartFile file = mock(MultipartFile.class);
        when(file.getContentType()).thenReturn("video/mp4");
        when(file.getSize()).thenReturn(10_000_000L);

        assertThrows(InvalidFileException.class, () -> fileValidator.validateInputFile(file));
    }

}
