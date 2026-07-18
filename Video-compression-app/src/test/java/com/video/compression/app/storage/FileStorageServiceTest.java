package com.video.compression.app.storage;

import com.video.compression.app.exception.FileStorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceTest {

    @Mock
    private MultipartFile multipartFile;

    @TempDir
    private Path tempDir;

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        fileStorageService = new FileStorageService();
    }

    private void givenTransferWritesContent(String content) throws IOException {
        doAnswer(invocation -> {
            Path destination = invocation.getArgument(0);
            Files.writeString(destination, content);
            return null;
        }).when(multipartFile).transferTo(any(Path.class));
    }

    @Test
    void shouldSaveUploadedFileSuccessfullyWhenTransferWritesRealContent() throws IOException {
        givenTransferWritesContent("fake video bytes");
        Path destination = tempDir.resolve("video.mp4");

        assertDoesNotThrow(() -> fileStorageService.saveUploadedFile(multipartFile, destination));

        assertTrue(Files.exists(destination));
    }

    @Test
    void shouldThrowFileStorageExceptionWhenTransferToThrowsIOException() throws IOException {
        doThrow(new IOException("disk full")).when(multipartFile).transferTo(any(Path.class));
        Path destination = tempDir.resolve("video.mp4");

        FileStorageException exception = assertThrows(
                FileStorageException.class, () -> fileStorageService.saveUploadedFile(multipartFile, destination)
        );

        assertTrue(exception.getMessage().contains("Failed to transfer"));
        assertFalse(Files.exists(destination));
    }

    @Test
    void shouldThrowFileStorageExceptionWhenFileWasNotActuallyCreated() {
        Path destination = tempDir.resolve("video.mp4");

        FileStorageException exception = assertThrows(
                FileStorageException.class, () -> fileStorageService.saveUploadedFile(multipartFile, destination)
        );

        assertTrue(exception.getMessage().contains("Failed to save temporary file"));
    }

    @Test
    void shouldThrowFileStorageExceptionWhenSavedFileIsEmpty() throws IOException {
        givenTransferWritesContent("");
        Path destination = tempDir.resolve("video.mp4");

        FileStorageException exception = assertThrows(
                FileStorageException.class, () -> fileStorageService.saveUploadedFile(multipartFile, destination)
        );

        assertTrue(exception.getMessage().contains("empty"));
    }

    @Test
    void shouldDeleteFileWhenCleaningUpAnExistingFile() throws IOException {
        Path fileToDelete = tempDir.resolve("temp-file.mp4");
        Files.writeString(fileToDelete, "some content");
        assertTrue(Files.exists(fileToDelete));

        fileStorageService.cleanUp(fileToDelete);

        assertFalse(Files.exists(fileToDelete));
    }

    @Test
    void shouldNotThrowWhenCleaningUpAPathThatDoesNotExist() {
        Path missingFile = tempDir.resolve("never-existed.mp4");

        assertDoesNotThrow(() -> fileStorageService.cleanUp(missingFile));
    }

    @Test
    void shouldNotThrowWhenCleaningUpANullPath() {
        assertDoesNotThrow(() -> fileStorageService.cleanUp(null));
    }
}