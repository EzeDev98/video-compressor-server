package com.video.compression.app.compression.ffmpeg;

import org.springframework.stereotype.Component;

@Component
public class FfmpegTimeCodeParser {

    public int parseTimeToSeconds(String timeStr) {
        if (timeStr == null || "N/A".equals(timeStr)) {
            return 0;
        }

        try {
            if (!timeStr.contains(":")) {
                double seconds = Double.parseDouble(timeStr);
                return (int) Math.abs(seconds);
            }

            String[] parts = timeStr.split(":");

            if (parts.length != 3 && parts.length != 2) {
                return 0;
            }

            double hours = 0, minutes, seconds;

            if (parts.length == 3) {
                hours = Double.parseDouble(parts[0]);
                minutes = Double.parseDouble(parts[1]);
                seconds = Double.parseDouble(parts[2]);
            } else {
                minutes = Double.parseDouble(parts[0]);
                seconds = Double.parseDouble(parts[1]);
            }

            double totalSeconds = hours * 3600 + minutes * 60 + seconds;
            return (int) Math.abs(totalSeconds);

        } catch (NumberFormatException e) {
            return 0;
        }
    }
}