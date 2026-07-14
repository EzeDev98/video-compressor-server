package com.video.compression.app.config;

import jakarta.servlet.MultipartConfigElement;
import org.springframework.boot.web.servlet.MultipartConfigFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;

@Configuration
public class MultipartConfig {

    private final CompressionProperties compressionProperties;

    public MultipartConfig(CompressionProperties compressionProperties) {
        this.compressionProperties = compressionProperties;
    }

    @Bean
    public MultipartConfigElement multipartConfigElement() {
        MultipartConfigFactory factory = new MultipartConfigFactory();
        DataSize maxiSze = DataSize.ofBytes(compressionProperties.getMaxFileSizeBytes());
        factory.setMaxFileSize(maxiSze);
        factory.setMaxRequestSize(maxiSze);
        return factory.createMultipartConfig();
    }
}
