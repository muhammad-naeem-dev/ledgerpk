package com.ledgerpk.transfer;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Kafka topics this module publishes to. Created at startup if they do not exist yet. */
@Configuration
public class TransferTopics {

    public static final String TRANSFERS = "ledgerpk.transfers";

    @Bean
    NewTopic transfersTopic() {
        return TopicBuilder.name(TRANSFERS).partitions(3).replicas(1).build();
    }
}