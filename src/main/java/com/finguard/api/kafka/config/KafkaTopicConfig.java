package com.finguard.api.kafka.config;

import org.apache.kafka.clients.admin.NewTopic;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic transactionCreatedTopic() {

        return TopicBuilder
                .name("finguard.transaction.created.v1")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic fraudAssessedTopic() {

        return TopicBuilder
                .name("finguard.fraud.assessed.v1")
                .partitions(3)
                .replicas(1)
                .build();
    }
}