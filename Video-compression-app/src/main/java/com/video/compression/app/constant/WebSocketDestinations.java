package com.video.compression.app.constant;

public final class WebSocketDestinations {

    private WebSocketDestinations() {
    }

    public static final String STOMP_ENDPOINT = "/progress";
    public static final String BROKER_PREFIX = "/topic";
    public static final String APPLICATION_PREFIX = "/app";
    public static final String PROGRESS_TOPIC = BROKER_PREFIX + "/update-progress";
}