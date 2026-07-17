package com.video.compression.app.compression.ffmpeg;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FfmpegTimeCodeParserTest {

    private final FfmpegTimeCodeParser ffmpegTimeCodeParser = new FfmpegTimeCodeParser();

    @Test
    void shouldParsePlainSecondsWithNoColon() {

        String input = "125.5";

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(125, result);
    }

    @Test
    void shouldReturnZeroWhenTheInputIsNull() {

        String input = null;

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(0, result);
    }

    @Test
    void shouldReturnZeroWhenInputIsNotAvailablePlaceholder() {

        String input = "N/A";

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(0, result);
    }

    @Test
    void shouldReturnZeroWhenPlainInputIsNotANumber() {

        String input = "abc";

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(0, result);
    }

    @Test
    void shouldParseMinuteAndSecond() {

        String input = "02:05";

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(125, result);

    }

    @Test
    void shouldParseHoursMinutesAndSeconds() {

        String input = "01:50:50";

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(6650, result);
    }

    @Test
    void shouldReturnZeroWhenColonFormatHasWrongPartCount() {

        String input = "1:2:3:4";

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(0, result);
    }

    @Test
    void shouldReturnZeroWhenColonFormatHasNonNumericPart() {

        String input = "aa:bb";

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(0, result);
    }

    @Test
    void shouldReturnAbsoluteValueForNegativePlainSeconds() {

        String input = "-125.5";

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(125, result);
    }

    @Test
    void shouldReturnZeroForInvalidTimeFormat() {

        String input = "01:02:03:04";

        int result = ffmpegTimeCodeParser.parseTimeToSeconds(input);

        assertEquals(0, result);
    }
}
