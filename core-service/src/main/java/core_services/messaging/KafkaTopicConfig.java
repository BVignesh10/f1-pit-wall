package core_services.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    NewTopic lapEventsTopic() {
        return TopicBuilder.name(RaceEventPublisher.LAP_TOPIC).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic pitEventsTopic() {
        return TopicBuilder.name(RaceEventPublisher.PIT_TOPIC).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic weatherEventsTopic() {
        return TopicBuilder.name(RaceEventPublisher.WEATHER_TOPIC).partitions(1).replicas(1).build();
    }
}