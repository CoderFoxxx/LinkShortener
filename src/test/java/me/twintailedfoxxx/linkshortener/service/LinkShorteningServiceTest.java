package me.twintailedfoxxx.linkshortener.service;

import me.twintailedfoxxx.linkshortener.entity.Link;
import me.twintailedfoxxx.linkshortener.repository.LinkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LinkShorteningServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private LinkRepository linkRepository;

    private LinkShorteningService service;

    @BeforeEach
    void setUp() {
        service = new LinkShorteningService(redisTemplate, linkRepository);
    }

    @Test
    void shorten_savesLinkAndCachesInRedis() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(linkRepository.save(any(Link.class))).thenAnswer(inv -> inv.getArgument(0));

        Link result = service.shorten("https://example.com/very/long/path");

        assertNotNull(result);
        assertEquals("https://example.com/very/long/path", result.getLongUrl());
        assertTrue(result.getCode().matches("[A-Za-z0-9]{8}"));
        verify(valueOperations).set(eq("link:" + result.getCode()), eq("https://example.com/very/long/path"), any(Duration.class));
    }

    @Test
    void shorten_retriesOnCodeCollision() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(linkRepository.save(any(Link.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"))
                .thenAnswer(inv -> inv.getArgument(0));

        Link result = service.shorten("https://example.com");

        assertNotNull(result);
        verify(linkRepository, times(2)).save(any(Link.class));
    }

    @Test
    void shorten_succeedsWhenRedisIsUnavailable() {
        LinkShorteningService serviceWithoutRedis = new LinkShorteningService(null, linkRepository);
        when(linkRepository.save(any(Link.class))).thenAnswer(inv -> inv.getArgument(0));

        Link result = serviceWithoutRedis.shorten("https://example.com");

        assertNotNull(result);
        assertEquals("https://example.com", result.getLongUrl());
    }

    @Test
    void resolve_returnsCachedUrlWithoutQueryingDatabase() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("link:AbCd1234")).thenReturn("https://example.com");

        Optional<String> resolved = service.resolve("AbCd1234");

        assertEquals(Optional.of("https://example.com"), resolved);
        verifyNoInteractions(linkRepository);
    }

    @Test
    void resolve_queriesDatabaseAndRepopulatesCacheOnMiss() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("link:AbCd1234")).thenReturn(null);
        when(linkRepository.findByCode("AbCd1234")).thenReturn(Optional.of(new Link("AbCd1234", "https://example.com")));

        Optional<String> resolved = service.resolve("AbCd1234");

        assertEquals(Optional.of("https://example.com"), resolved);
        verify(valueOperations).set(eq("link:AbCd1234"), eq("https://example.com"), any(Duration.class));
    }

    @Test
    void resolve_fallsBackToDatabaseWhenRedisThrows() {
        when(redisTemplate.opsForValue()).thenThrow(new RuntimeException("Redis down"));
        when(linkRepository.findByCode("AbCd1234")).thenReturn(Optional.of(new Link("AbCd1234", "https://example.com")));

        Optional<String> resolved = service.resolve("AbCd1234");

        assertEquals(Optional.of("https://example.com"), resolved);
    }

    @Test
    void resolve_returnsEmptyWhenCodeDoesNotExist() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("link:Missing1")).thenReturn(null);
        when(linkRepository.findByCode("Missing1")).thenReturn(Optional.empty());

        Optional<String> resolved = service.resolve("Missing1");

        assertTrue(resolved.isEmpty());
    }
}
