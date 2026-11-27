package me.twintailedfoxxx.linkshortener.analytics.consumer;

import me.twintailedfoxxx.linkshortener.analytics.event.ClickEvent;
import me.twintailedfoxxx.linkshortener.analytics.repository.ClickEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClickEventConsumerTest {

    @Mock
    private ClickEventRepository repository;

    @Test
    void consume_normalizesReferrerAndUserAgentAndSaves() {
        ClickEventConsumer consumer = new ClickEventConsumer(repository);
        Instant clickedAt = Instant.parse("2026-11-27T12:00:00Z");
        ClickEvent event = new ClickEvent(
                "AbCd1234",
                clickedAt,
                "https://news.ycombinator.com/item?id=123",
                "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 Mobile/15E148 Safari/604.1",
                "abc123hash"
        );

        consumer.consume(event);

        verify(repository).save("AbCd1234", clickedAt, "news.ycombinator.com", "Mobile", "Safari", "abc123hash");
    }

    @Test
    void consume_handlesMissingReferrerAndUserAgent() {
        ClickEventConsumer consumer = new ClickEventConsumer(repository);
        Instant clickedAt = Instant.parse("2026-11-27T12:00:00Z");
        ClickEvent event = new ClickEvent("AbCd1234", clickedAt, null, null, null);

        consumer.consume(event);

        verify(repository).save("AbCd1234", clickedAt, "Direct", "Unknown", "Unknown", "");
    }
}
