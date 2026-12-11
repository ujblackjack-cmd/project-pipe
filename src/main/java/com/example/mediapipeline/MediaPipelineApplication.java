package com.example.mediapipeline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MediaPipelineApplication {

    public static void main(String[] args) {
        SpringApplication.run(MediaPipelineApplication.class, args);
    }
    
}