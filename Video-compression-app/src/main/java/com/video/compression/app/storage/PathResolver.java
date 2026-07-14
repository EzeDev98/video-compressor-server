package com.video.compression.app.storage;

import com.video.compression.app.exception.OutputDirectoryException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Component
public class PathResolver {

    public Path createTempFilePath(String originalFilename, String outputFolder) {
        String safeFilename = sanitizeFilename(originalFilename);
        String uuid = UUID.randomUUID().toString();
        return Paths.get(outputFolder).resolve("temp_" + uuid + "_" + safeFilename);
    }

    public Path createOutputPath(String originalFilename, String outputFolder) {
        String safeFilename = sanitizeFilename(originalFilename);
        return Paths.get(outputFolder).resolve("compressed_" + safeFilename);
    }

    public Path prepareOutputDirectory(String outputFolder) {
        try {
            Path folderPath = Paths.get(outputFolder).toAbsolutePath().normalize();
            Files.createDirectories(folderPath);
            return folderPath;
        } catch (IOException e) {
            throw new OutputDirectoryException("Failed to prepare output directory: " + outputFolder, e);
        }
    }

    private String sanitizeFilename(String filename) {
        return filename.replaceAll("[^a-zA-Z0-9.-]", "_");
    }
}