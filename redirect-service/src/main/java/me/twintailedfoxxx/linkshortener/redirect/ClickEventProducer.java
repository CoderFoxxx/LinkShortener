package me.twintailedfoxxx.linkshortener.redirect;

import lombok.extern.log4j.Log4j2;
import me.twintailedfoxxx.linkshortener.redirect.event.ClickEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@Log4j2
public class ClickEventProducer {
    public static final String TOPIC = "link-clicks";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public ClickEventProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publish(ClickEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(TOPIC, event.code(), payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.warn("Failed to publish click event for code {}: {}", event.code(), ex.getMessage());
                        }
                    });
        } catch (Exception ex) {
            log.warn("Failed to send click event for code {}: {}", event.code(), ex.getMessage());
        }
    }
}
