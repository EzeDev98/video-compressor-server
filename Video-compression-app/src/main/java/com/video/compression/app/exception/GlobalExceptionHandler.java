package com.video.compression.app.exception;

import com.video.compression.app.dto.ErrorResponse;
import com.video.compression.app.enums.ResponseStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.concurrent.CompletionException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ActiveJobNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleActiveJobNotFound(ActiveJobNotFoundException ex) {
        log.warn("Job not found: {}", ex.getMessage());
        return errorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidFileException.class)
    public ResponseEntity<ErrorResponse> handleInvalidFile(InvalidFileException ex) {
        log.warn("Invalid file: {}", ex.getMessage());
        return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(InvalidCompressionProfileException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCompressionProfile(InvalidCompressionProfileException ex) {
        log.warn("Invalid compression profile: {}", ex.getMessage());
        return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
        log.warn("Missing required parameter: {}", ex.getMessage());
        return errorResponse(HttpStatus.BAD_REQUEST, "Missing required parameter: " + ex.getParameterName());
    }

    @ExceptionHandler(InsufficientDiskSpaceException.class)
    public ResponseEntity<ErrorResponse> handleInsufficientDiskSpace(InsufficientDiskSpaceException ex) {
        log.error("Insufficient disk space: {}", ex.getMessage());
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(FileStorageException.class)
    public ResponseEntity<ErrorResponse> handleFileStorage(FileStorageException ex) {
        log.error("File storage failed: {}", ex.getMessage());
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(VideoDurationProbeException.class)
    public ResponseEntity<ErrorResponse> handleVideoDurationProbe(VideoDurationProbeException ex) {
        log.error("Failed to determine video duration: {}", ex.getMessage());
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(CompressionFailedException.class)
    public ResponseEntity<ErrorResponse> handleCompressionFailed(CompressionFailedException ex) {
        log.error("Compression failed: {}", ex.getMessage());
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(CompressionTimeoutException.class)
    public ResponseEntity<ErrorResponse> handleCompressionTimeout(CompressionTimeoutException ex) {
        log.error("Compression timed out: {}", ex.getMessage());
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(CompressionProfileNotConfiguredException.class)
    public ResponseEntity<ErrorResponse> handleCompressionProfileNotConfigured(CompressionProfileNotConfiguredException ex) {
        log.error("Compression profile misconfiguration: {}", ex.getMessage());
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Compression profile is not available");
    }

    @ExceptionHandler(CompressionProcessStartException.class)
    public ResponseEntity<ErrorResponse> handleCompressionProcessStartException(CompressionProcessStartException ex) {
        log.error("Starting FFmpeg process Failed: {}", ex.getMessage());
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(OutputDirectoryException.class)
    public ResponseEntity<ErrorResponse> handleOutputDirectoryException(OutputDirectoryException ex) {
        log.error("Output directory preparation failed: {}", ex.getMessage());
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(CompressionInterruptedException.class)
    public ResponseEntity<ErrorResponse> handleCompressionInterruptedException(CompressionInterruptedException ex) {
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(ResponseMappingException.class)
    public ResponseEntity<ErrorResponse> handleResponseMappingException(ResponseMappingException ex) {
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    @ExceptionHandler(DownloadFileNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDownloadFileNotFound(DownloadFileNotFoundException ex) {
        log.warn("Download file not found: {}", ex.getMessage());
        return errorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidDownloadRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDownloadRequest(InvalidDownloadRequestException ex) {
        log.warn("Invalid download request: {}", ex.getMessage());
        return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(CompletionException.class)
    public ResponseEntity<ErrorResponse> handleCompletionException(CompletionException ex) {
        Throwable cause = ex.getCause();

        if (cause instanceof ActiveJobNotFoundException notFound) {
            return handleActiveJobNotFound(notFound);
        }
        if (cause instanceof InvalidFileException invalidFile) {
            return handleInvalidFile(invalidFile);
        }
        if (cause instanceof InvalidCompressionProfileException invalidProfile) {
            return handleInvalidCompressionProfile(invalidProfile);
        }
        if (cause instanceof InsufficientDiskSpaceException diskSpace) {
            return handleInsufficientDiskSpace(diskSpace);
        }
        if (cause instanceof FileStorageException fileStorage) {
            return handleFileStorage(fileStorage);
        }
        if (cause instanceof VideoDurationProbeException durationProbe) {
            return handleVideoDurationProbe(durationProbe);
        }
        if (cause instanceof CompressionFailedException compressionFailed) {
            return handleCompressionFailed(compressionFailed);
        }
        if (cause instanceof CompressionTimeoutException compressionTimeout) {
            return handleCompressionTimeout(compressionTimeout);
        }

        log.error("Unhandled async error", cause);
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Unknown error occurred");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnknown(Exception ex) {
        log.error("Unhandled error", ex);
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Unknown error occurred");
    }

    private ResponseEntity<ErrorResponse> errorResponse(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(ResponseStatus.ERROR, message));
    }
}