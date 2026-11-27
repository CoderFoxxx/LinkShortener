package me.twintailedfoxxx.linkshortener.redirect.service;

import lombok.extern.log4j.Log4j2;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Optional;

@Service
@Log4j2
public class RedirectService {
    private final StringRedisTemplate redisTemplate;
    private final RestClient restClient;

    public RedirectService(StringRedisTemplate stringRedisTemplate, RestClient.Builder restClientBuilder) {
        this.redisTemplate = stringRedisTemplate;
        this.restClient = restClientBuilder.build();
    }

    public Optional<String> resolve(String code) {
        String key = "link:" + code;

        if (redisTemplate != null) {
            try {
                String cached = redisTemplate.opsForValue().get(key);
                if (cached != null) {
                    return Optional.of(cached);
                }
            } catch (Exception ex) {
                log.warn("Failed to get from Redis: {}. Falling back to links-service", ex.getMessage(), ex);
            }
        }

        String longUrl;
        try {
            longUrl = restClient.get()
                    .uri("http://links-service/internal/links/{code}", code)
                    .retrieve()
                    .body(String.class);

            if (redisTemplate != null && longUrl != null) {
                try {
                    redisTemplate.opsForValue().set(key, longUrl, Duration.ofMinutes(10));
                } catch (Exception ex) {
                    log.warn("Failed to repopulate cache: {}", ex.getMessage(), ex);
                }
            }
        } catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();
        }

        return Optional.ofNullable(longUrl);
    }
}
