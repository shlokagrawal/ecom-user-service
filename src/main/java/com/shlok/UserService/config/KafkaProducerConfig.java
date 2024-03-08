package com.shlok.UserService.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducerConfig {
    private KafkaTemplate<String, String> kafkaTemplate;

    public KafkaProducerConfig(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // sendMessage method will push the message to the given topic in Kafka.
    public void sendMessage(String topic, String message) {
        kafkaTemplate.send(topic, message);
    }

}

// NOTES
/*
* Why message is in String format?
* because we are sending JSON, serialized object. So, we need to convert the object to a string format.
* when we are sending the object to some other service, component, or system, we need to serialize it.
* so message is sent in a serialized format.
* Kafka is a distributed system, so it needs to serialize the object to send it to the other systems.
* */

/*
* message is sent in a serialized way. So, we will have to serialize the object before sending it to Kafka.
* ObjectMapper class is used to serialize the object.
* */
