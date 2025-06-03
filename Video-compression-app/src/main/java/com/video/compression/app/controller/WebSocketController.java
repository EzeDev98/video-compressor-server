package com.video.compression.app.controller;

import com.video.compression.app.response.CompressionProgress;
import com.video.compression.app.service.WebSocketService;
import org.springframework.stereotype.Controller;

@Controller
public class WebSocketController {

    private final WebSocketService socketService;

    public WebSocketController(WebSocketService socketService) {
        this.socketService = socketService;
    }

    public void sendCompressionProgress(CompressionProgress progress) {
        socketService.sendProgressUpdate(progress);
    }
}
