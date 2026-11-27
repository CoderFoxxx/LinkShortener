package me.twintailedfoxxx.linkshortener.redirect;

import lombok.extern.log4j.Log4j2;
import me.twintailedfoxxx.linkshortener.redirect.event.ClickEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@Log4j2
public class ClickEventProducer {
    public static final String TOPIC = "link-clicks";

    private final KafkaTemplate<String, ClickEvent> kafkaTemplate;

    public ClickEventProducer(KafkaTemplate<String, ClickEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(ClickEvent event) {
        try {
            kafkaTemplate.send(TOPIC, event.code(), event)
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
