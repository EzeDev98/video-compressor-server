package com.video.compression.app.utils;

import com.video.compression.app.response.SuccessResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class ResponseMapper {

    private static final Logger logger = LoggerFactory.getLogger(ResponseMapper.class);

    public SuccessResponse createSuccessResponse(Path inputPath, Path outputPath) throws IOException {
        long originalSize = Files.size(inputPath);
        long compressedSize = Files.size(outputPath);
        double ratio = (1 - (double) compressedSize / originalSize) * 100;

        logger.info("Compression successful. Original: {} MB, Compressed: {} MB ({}% reduction)",
                originalSize / (1024 * 1024),
                compressedSize / (1024 * 1024),
                String.format("%.1f", ratio));

        return new SuccessResponse(
                "COMPLETED",
                "Video compression successful",
                outputPath.toString(),
                originalSize,
                compressedSize,
                100.0
        );
    }
}
