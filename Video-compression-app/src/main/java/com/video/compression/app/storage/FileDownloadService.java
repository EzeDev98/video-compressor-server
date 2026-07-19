package com.video.compression.app.storage;

import com.video.compression.app.config.CompressionProperties;
import com.video.compression.app.exception.DownloadFileNotFoundException;
import com.video.compression.app.exception.InvalidDownloadRequestException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
public class FileDownloadService {

    private final CompressionProperties compressionProperties;

    public FileDownloadService(CompressionProperties compressionProperties) {
        this.compressionProperties = compressionProperties;
    }

    public Resource loadAsResource(String filename) {
        Path file = resolveWithinOutputFolder(filename);

        if (!Files.exists(file) || !Files.isReadable(file)) {
            throw new DownloadFileNotFoundException("Compressed file not found: " + filename);
        }

        try {
            return new UrlResource(file.toUri());
        } catch (MalformedURLException e) {
            throw new DownloadFileNotFoundException("Compressed file not found: " + filename);
        }
    }

    public void deleteAfterDownload(String filename) {
        try {
            Files.deleteIfExists(resolveWithinOutputFolder(filename));
        } catch (IOException ignored) {
            // Best-effort — a leftover file is a disk-space concern for later,
            // not a reason to fail a download that already succeeded.
        }
    }

    private Path resolveWithinOutputFolder(String filename) {
        if (filename == null || filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new InvalidDownloadRequestException("Invalid filename: " + filename);
        }

        Path outputFolder = Paths.get(compressionProperties.getOutputFolder()).toAbsolutePath().normalize();
        Path resolved = outputFolder.resolve(filename).normalize();

        if (!resolved.startsWith(outputFolder)) {
            throw new InvalidDownloadRequestException("Invalid filename: " + filename);
        }

        return resolved;
    }
}