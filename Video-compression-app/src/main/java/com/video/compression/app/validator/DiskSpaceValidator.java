package com.video.compression.app.validator;

import com.video.compression.app.exception.InsufficientDiskSpaceException;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
public class DiskSpaceValidator {

    public void checkDiskSpace(long fileSize, Path folderPath) {
        long requiredSpace = fileSize * 2;
        long availableSpace = folderPath.toFile().getUsableSpace();
        if (availableSpace < requiredSpace) {
            throw new InsufficientDiskSpaceException(String.format("Insufficient disk space. Required: %d MB, Available: %d MB", requiredSpace / (1024 * 1024), availableSpace / (1024 * 1024)));
        }
    }
}