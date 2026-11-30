package me.twintailedfoxxx.linkshortener.redirect.service;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Optional;

@Service
@Log4j2
public class RedirectService {
    private final StringRedisTemplate redisTemplate;
    private final RestClient restClient;
    private final Duration cacheTtl;

    public RedirectService(
            StringRedisTemplate stringRedisTemplate,
            RestClient.Builder restClientBuilder,
            @Value("${links-service.uri:http://links-service:8081}") String linksServiceUri,
            @Value("${link-shortener.redis-ttl-minutes:10}") long redisTtlMinutes) {
        this.redisTemplate = stringRedisTemplate;
        this.restClient = restClientBuilder.baseUrl(linksServiceUri).build();
        this.cacheTtl = Duration.ofMinutes(Math.max(1L, redisTtlMinutes));
    }

    public Optional<ResolveResult> resolve(String code) {
        String key = "link:" + code;

        if (redisTemplate != null) {
            try {
                String cached = redisTemplate.opsForValue().get(key);
                if (cached != null) {
                    return Optional.of(new ResolveResult(cached, true));
                }
            } catch (Exception ex) {
                log.warn("Failed to get from Redis: {}. Falling back to links-service", ex.getMessage(), ex);
            }
        }

        InternalLinkResponse response;
        try {
            response = restClient.get()
                    .uri("/internal/links/{code}", code)
                    .retrieve()
                    .body(InternalLinkResponse.class);
        } catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();
        } catch (HttpClientErrorException.Gone ex) {
            throw new ResponseStatusException(HttpStatus.GONE, "This link has expired or has already been used.");
        }

        if (response == null || response.longUrl() == null) {
            return Optional.empty();
        }

        if (redisTemplate != null && !response.oneTime()) {
            long ttlSeconds = response.remainingTtlSeconds() != null
                    ? Math.min(cacheTtl.getSeconds(), response.remainingTtlSeconds())
                    : cacheTtl.getSeconds();
            if (ttlSeconds > 0) {
                try {
                    redisTemplate.opsForValue().set(key, response.longUrl(), Duration.ofSeconds(ttlSeconds));
                } catch (Exception ex) {
                    log.warn("Failed to repopulate cache: {}", ex.getMessage(), ex);
                }
            }
        }

        return Optional.of(new ResolveResult(response.longUrl(), false));
    }

    public record InternalLinkResponse(String longUrl, boolean oneTime, Long remainingTtlSeconds) {}
    public record ResolveResult(String longUrl, boolean cacheHit) {}
}
