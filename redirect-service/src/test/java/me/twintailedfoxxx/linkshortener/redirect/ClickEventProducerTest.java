package me.twintailedfoxxx.linkshortener.redirect;

import me.twintailedfoxxx.linkshortener.redirect.event.ClickEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClickEventProducerTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Test
    void publish_sendsEventToKafkaTopic() {
        ClickEventProducer producer = new ClickEventProducer(kafkaTemplate, objectMapper);
        ClickEvent event = new ClickEvent(
                "AbCd1234", "11111111-1111-1111-1111-111111111111", Instant.now(), "https://google.com", "Mozilla/5.0",
                "hash", "en-US", "US", "twitter", "social", "launch", true, 3L
        );
        when(kafkaTemplate.send(eq(ClickEventProducer.TOPIC), eq("AbCd1234"), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        producer.publish(event);

        verify(kafkaTemplate).send(eq(ClickEventProducer.TOPIC), eq("AbCd1234"), contains("\"code\":\"AbCd1234\""));
    }

    @Test
    void publish_doesNotThrowWhenKafkaFails() {
        ClickEventProducer producer = new ClickEventProducer(kafkaTemplate, objectMapper);
        ClickEvent event = new ClickEvent(
                "AbCd1234", "", Instant.now(), null, null,
                "", null, null, null, null, null, false, 12L
        );
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("Kafka unavailable"));

        assertDoesNotThrow(() -> producer.publish(event));
    }
}
