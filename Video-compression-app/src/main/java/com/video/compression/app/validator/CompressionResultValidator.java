package com.video.compression.app.validator;

import com.video.compression.app.exception.CompressionFailedException;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class CompressionResultValidator {

    public void validateCompressionResult(Path outputPath, int exitCode) {
        if (exitCode != 0) {
            throw new CompressionFailedException("FFmpeg compression failed. Exit code: " + exitCode);
        }
        if (!Files.exists(outputPath)) {
            throw new CompressionFailedException("Compressed output file was not created");
        }
    }
}