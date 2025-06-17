package com.video.compression.app.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Component
public class UtilityService {

    private static final Logger logger = LoggerFactory.getLogger(UtilityService.class);

    public Path createTempFilePath(String originalFilename, String compressedVideosFolder) {
        String safeFilename = sanitizeFilename(originalFilename);
        String uuid = UUID.randomUUID().toString();
        return Paths.get(compressedVideosFolder).resolve("temp_" + uuid + "_" + safeFilename);
    }

    public Path createOutputPath(String originalFilename, String compressedVideosFolder) {
        String safeFilename = sanitizeFilename(originalFilename);
        return Paths.get(compressedVideosFolder).resolve("compressed_" + safeFilename);
    }

    public Path prepareOutputDirectory(String compressedVideosFolder) throws IOException {
        Path folderPath = Paths.get(compressedVideosFolder).toAbsolutePath().normalize();
        Files.createDirectories(folderPath);
        return folderPath;
    }

    public void saveUploadedFile(MultipartFile file, Path tempInputPath) throws IOException {
        file.transferTo(tempInputPath);
        if (!Files.exists(tempInputPath)) {
            throw new IOException("Failed to save temporary file: " + tempInputPath);
        }
        if (Files.size(tempInputPath) == 0) {
            throw new IOException("Saved temporary file is empty: " + tempInputPath);
        }
    }

    public void cleanUp(Path path) {
        try {
            if (path != null && Files.exists(path)) {
                Files.delete(path);
                logger.debug("Deleted temporary file: {}", path);
            }
        } catch (IOException e) {
            logger.warn("Failed to delete file {}: {}", path, e.getMessage());
        }
    }

    private String sanitizeFilename(String filename) {
        return filename.replaceAll("[^a-zA-Z0-9.-]", "_");
    }
}
