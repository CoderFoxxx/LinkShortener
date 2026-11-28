package me.twintailedfoxxx.linkshortener.analytics.consumer;

import me.twintailedfoxxx.linkshortener.analytics.event.ClickEvent;
import me.twintailedfoxxx.linkshortener.analytics.repository.ClickEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClickEventConsumerTest {

    @Mock
    private ClickEventRepository repository;

    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    @Test
    void consume_normalizesFieldsAndSaves() {
        ClickEventConsumer consumer = new ClickEventConsumer(repository, objectMapper);
        Instant clickedAt = Instant.parse("2026-11-27T12:00:00Z");
        ClickEvent event = new ClickEvent(
                "AbCd1234",
                clickedAt,
                "https://news.ycombinator.com/item?id=123",
                "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 Mobile/15E148 Safari/604.1",
                "abc123hash",
                "en-US,en;q=0.9",
                "us",
                "twitter",
                "social",
                "launch",
                true,
                4L
        );

        consumer.consume(event);

        verify(repository).save(
                "AbCd1234", clickedAt, "news.ycombinator.com", "Mobile", "Safari",
                "iOS", "en", "US", "twitter", "social", "launch", true, 4L, "abc123hash"
        );
    }

    @Test
    void consume_deserializesJsonPayloadWithDefaults() {
        ClickEventConsumer consumer = new ClickEventConsumer(repository, objectMapper);
        String json = """
                {"code":"AbCd1234","clickedAt":"2026-11-27T12:00:00Z"}
                """;

        consumer.consume(json);

        verify(repository).save(
                "AbCd1234", Instant.parse("2026-11-27T12:00:00Z"), "Direct", "Unknown", "Unknown",
                "Unknown", "Unknown", "Unknown", "", "", "", false, 0L, ""
        );
    }
}
