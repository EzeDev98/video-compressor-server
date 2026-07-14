package com.video.compression.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@ConfigurationPropertiesScan
@SpringBootApplication
public class VideoCompressionAppApplication {

	public static void main(String[] args) {
		SpringApplication.run(VideoCompressionAppApplication.class, args);
	}

}
