package com.video.compression.app.service;

import com.video.compression.app.response.CompressionProgress;

public interface WebSocketService {
    void sendProgressUpdate(CompressionProgress progress);
}
