package com.video.compression.app.validator;

import com.video.compression.app.config.CompressionProperties;
import com.video.compression.app.exception.InvalidFileException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class FileValidator {

    private final CompressionProperties compressionProperties;

    public FileValidator(CompressionProperties compressionProperties) {
        this.compressionProperties = compressionProperties;
    }

    public void validateInputFile(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("video")) {
            throw new InvalidFileException("Invalid file type: " + contentType);
        }

        long maxSize = compressionProperties.getMaxFileSizeBytes();
        if (file.getSize() > maxSize) {
            long maxSizeMb = maxSize / (1024 * 1024);
            throw new InvalidFileException("File size exceeds maximum limit of " + maxSizeMb + "MB");
        }
    }
}