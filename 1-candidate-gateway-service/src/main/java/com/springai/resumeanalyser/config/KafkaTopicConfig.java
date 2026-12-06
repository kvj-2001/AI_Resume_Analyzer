package com.springai.resumeanalyser.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic resumeEvalRequestsTopic() {
        return TopicBuilder.name("resume-eval-requests")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic resumeEvalResultsTopic() {
        return TopicBuilder.name("resume-eval-results")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
