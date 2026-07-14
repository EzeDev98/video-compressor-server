package com.video.compression.app.service.impl;

import com.video.compression.app.constant.WebSocketDestinations;
import com.video.compression.app.response.CompressionProgress;
import com.video.compression.app.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class WebSocketServiceImpl implements WebSocketService {
    private static final Logger log = LoggerFactory.getLogger(WebSocketServiceImpl.class);

    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketServiceImpl(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void sendProgressUpdate(CompressionProgress progress) {
        messagingTemplate.convertAndSend(WebSocketDestinations.PROGRESS_TOPIC, progress);
    }
}
