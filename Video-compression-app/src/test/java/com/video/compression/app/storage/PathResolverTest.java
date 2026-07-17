package com.video.compression.app.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PathResolverTest {

    private final PathResolver pathResolver = new PathResolver();

    @Test
    void shouldCreateTempFilePathWithSanitizedFilename() {
        Path result = pathResolver.createTempFilePath("my video!.mp4", "/some/output/folder");

        String filename = result.getFileName().toString();
        assertTrue(filename.startsWith("temp_"));
        assertTrue(filename.endsWith("_my_video_.mp4"));
    }

    @Test
    void shouldCreateOutputPathWithSanitizedFilename() {
        Path result = pathResolver.createOutputPath("my video!.mp4", "/some/output/folder");

        assertEquals("compressed_my_video_.mp4", result.getFileName().toString());
    }

    @Test
    void shouldGenerateDifferentTempFilePathsForSameFilename() {
        Path first = pathResolver.createTempFilePath("video.mp4", "/some/output/folder");
        Path second = pathResolver.createTempFilePath("video.mp4", "/some/output/folder");

        assertNotEquals(first, second);
    }

    @Test
    void shouldCreateOutputDirectoryWhenItDoesNotExist(@TempDir Path tempDir) throws IOException {
        Path targetFolder = tempDir.resolve("nested/output/folder");
        assertFalse(Files.exists(targetFolder));

        Path result = pathResolver.prepareOutputDirectory(targetFolder.toString());

        assertTrue(Files.exists(result));
        assertTrue(Files.isDirectory(result));
    }

    @Test
    void shouldNotFailWhenOutputDirectoryAlreadyExists(@TempDir Path tempDir) throws IOException {
        Path result = pathResolver.prepareOutputDirectory(tempDir.toString());
        assertTrue(Files.exists(result));
    }
}