package com.video.compression.app.mapper;

import com.video.compression.app.dto.CompressionSuccessResponse;
import com.video.compression.app.enums.ResponseStatus;
import com.video.compression.app.exception.ResponseMappingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class ResponseMapper {

    private static final Logger log = LoggerFactory.getLogger(ResponseMapper.class);

    public CompressionSuccessResponse createSuccessResponse(Path inputPath, Path outputPath) {
        long originalSize;
        long compressedSize;

        try {
            originalSize = Files.size(inputPath);
            compressedSize = Files.size(outputPath);
        } catch (IOException e) {
            throw new ResponseMappingException("Failed to read file size while building success response for: " + outputPath, e);
        }

        double percentage = originalSize > 0 ? (1 - (double) compressedSize / originalSize) * 100 : 0.0;

        String downloadUrl = "/video/download/" + outputPath.getFileName().toString();

        log.info("Compression successful. Original: {} MB, Compressed: {} MB ({}% reduction)", originalSize / (1024 * 1024), compressedSize / (1024 * 1024), String.format("%.1f", percentage));
        return new CompressionSuccessResponse(ResponseStatus.COMPLETED, "Video compression successful", outputPath.toString(), originalSize, compressedSize, percentage, downloadUrl);
    }
}