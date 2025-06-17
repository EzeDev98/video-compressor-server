package com.video.compression.app.utils;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class ValidatorService {

    public void validateInputFile(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("video")) {
            throw new IllegalArgumentException("Invalid file type: " + contentType);
        }
        if (file.getSize() > 2L * 1024 * 1024 * 1024) {
            throw new IllegalArgumentException("File size exceeds maximum limit of 2GB");
        }
    }

    public void checkDiskSpace(long fileSize, Path folderPath) throws IOException {
        long requiredSpace = fileSize * 2;
        long availableSpace = folderPath.toFile().getUsableSpace();
        if (availableSpace < requiredSpace) {
            throw new IOException(String.format(
                    "Insufficient disk space. Required: %d MB, Available: %d MB",
                    requiredSpace / (1024 * 1024),
                    availableSpace / (1024 * 1024))
            );
        }
    }

    public void validateCompressionResult(Path outputPath, int exitCode) throws IOException {
        if (exitCode != 0) {
            throw new IOException("FFmpeg compression failed. Exit code: " + exitCode);
        }
        if (!Files.exists(outputPath)) {
            throw new IOException("Compressed output file was not created");
        }
    }
}
