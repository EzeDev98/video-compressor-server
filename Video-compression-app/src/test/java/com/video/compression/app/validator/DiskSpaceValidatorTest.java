package com.video.compression.app.validator;


import com.video.compression.app.exception.InsufficientDiskSpaceException;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DiskSpaceValidatorTest {
    private final DiskSpaceValidator validator = new DiskSpaceValidator();
    private final Path realDirectory = Path.of(System.getProperty("java.io.tmpdir"));

    @Test
    void shouldNotThrowWhenEnoughDiskSpaceIsAvailable() {

        long smallFileSize = 1024;

        assertDoesNotThrow(() -> validator.checkDiskSpace(smallFileSize, realDirectory));
    }

    @Test
    void shouldThrowInsufficientDiskSpaceExceptionWhenNotEnoughDiskIsAvailable() {
        long impossiblyLargeFileSize = Long.MAX_VALUE / 2;

        InsufficientDiskSpaceException exception = assertThrows(InsufficientDiskSpaceException.class, () -> validator.checkDiskSpace(impossiblyLargeFileSize, realDirectory));

        assertTrue(exception.getMessage().contains("Insufficient disk space"));
    }


}
