package me.twintailedfoxxx.linkshortener.redirect;

import me.twintailedfoxxx.linkshortener.redirect.event.ClickEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClickEventProducerTest {

    @Mock
    private KafkaTemplate<String, ClickEvent> kafkaTemplate;

    @Test
    void publish_sendsEventToKafkaTopic() {
        ClickEventProducer producer = new ClickEventProducer(kafkaTemplate);
        ClickEvent event = new ClickEvent("AbCd1234", Instant.now(), "https://google.com", "Mozilla/5.0", "hash");
        when(kafkaTemplate.send(ClickEventProducer.TOPIC, "AbCd1234", event))
                .thenReturn(CompletableFuture.completedFuture(null));

        producer.publish(event);

        verify(kafkaTemplate).send(ClickEventProducer.TOPIC, "AbCd1234", event);
    }

    @Test
    void publish_doesNotThrowWhenKafkaFails() {
        ClickEventProducer producer = new ClickEventProducer(kafkaTemplate);
        ClickEvent event = new ClickEvent("AbCd1234", Instant.now(), null, null, "");
        when(kafkaTemplate.send(anyString(), anyString(), any()))
                .thenThrow(new RuntimeException("Kafka unavailable"));

        assertDoesNotThrow(() -> producer.publish(event));
    }
}
