package com.video.compression.app.storage;

import com.video.compression.app.exception.FileStorageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    public void saveUploadedFile(MultipartFile file, Path tempInputPath) {
        try {
            file.transferTo(tempInputPath);
        } catch (IOException e) {
            throw new FileStorageException("Failed to transfer uploaded file to: " + tempInputPath, e);
        }

        if (!Files.exists(tempInputPath)) {
            throw new FileStorageException("Failed to save temporary file: " + tempInputPath);
        }

        long size;
        try {
            size = Files.size(tempInputPath);
        } catch (IOException e) {
            throw new FileStorageException("Failed to read size of saved temporary file: " + tempInputPath, e);
        }

        if (size == 0) {
            throw new FileStorageException("Saved temporary file is empty: " + tempInputPath);
        }
    }

    public void cleanUp(Path path) {
        try {
            if (path != null && Files.exists(path)) {
                Files.delete(path);
                log.debug("Deleted temporary file: {}", path);
            }
        } catch (IOException e) {
            log.warn("Failed to delete file {}: {}", path, e.getMessage());
        }
    }
}