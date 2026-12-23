package com.example.flow_manager.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@EnableConfigurationProperties(KafkaTopicsProperties.class)
public class KafkaTopicsConfig {

    @Bean
    public NewTopic toConvertTopic(KafkaTopicsProperties properties) {
        return TopicBuilder.name(properties.toConvertTopic())
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic convertedTopic(KafkaTopicsProperties properties) {
        return TopicBuilder.name(properties.convertedTopic())
                .partitions(1)
                .replicas(1)
                .build();
    }
}