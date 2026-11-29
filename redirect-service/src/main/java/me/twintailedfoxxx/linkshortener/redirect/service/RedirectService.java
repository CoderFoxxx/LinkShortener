package me.twintailedfoxxx.linkshortener.redirect.service;

import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
@Log4j2
public class RedirectService {
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redisTemplate;
    private final RestClient restClient;

    public RedirectService(
            StringRedisTemplate stringRedisTemplate,
            RestClient.Builder restClientBuilder,
            @Value("${links-service.uri:http://links-service:8081}") String linksServiceUri) {
        this.redisTemplate = stringRedisTemplate;
        this.restClient = restClientBuilder.baseUrl(linksServiceUri).build();
    }

    public Optional<ResolveResult> resolve(String code) {
        String urlKey = "link:" + code;
        String ownerKey = "link:owner:" + code;

        if (redisTemplate != null) {
            try {
                List<String> values = redisTemplate.opsForValue().multiGet(List.of(urlKey, ownerKey));
                if (values != null && !values.isEmpty() && values.get(0) != null) {
                    String cachedUrl = values.get(0);
                    String cachedOwner = values.size() > 1 ? values.get(1) : null;
                    if (cachedOwner == null) {
                        cachedOwner = fetchAndCacheOwner(code, ownerKey);
                    }
                    return Optional.of(new ResolveResult(cachedUrl, cachedOwner, true));
                }
            } catch (Exception ex) {
                log.warn("Failed to get from Redis: {}. Falling back to links-service", ex.getMessage(), ex);
            }
        }

        String longUrl;
        try {
            longUrl = restClient.get()
                    .uri("/internal/links/{code}", code)
                    .retrieve()
                    .body(String.class);
        } catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();
        }

        if (longUrl == null) {
            return Optional.empty();
        }

        String linkOwner = fetchOwner(code);
        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(urlKey, longUrl, CACHE_TTL);
                if (linkOwner != null && !linkOwner.isBlank()) {
                    redisTemplate.opsForValue().set(ownerKey, linkOwner, CACHE_TTL);
                }
            } catch (Exception ex) {
                log.warn("Failed to repopulate cache: {}", ex.getMessage(), ex);
            }
        }

        return Optional.of(new ResolveResult(longUrl, linkOwner, false));
    }

    private String fetchAndCacheOwner(String code, String ownerKey) {
        String owner = fetchOwner(code);
        if (owner != null && !owner.isBlank() && redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(ownerKey, owner, CACHE_TTL);
            } catch (Exception ex) {
                log.warn("Failed to cache link owner: {}", ex.getMessage());
            }
        }
        return owner;
    }

    private String fetchOwner(String code) {
        try {
            String owner = restClient.get()
                    .uri("/internal/links/{code}/owner", code)
                    .retrieve()
                    .body(String.class);
            return owner != null ? owner.replace("\"", "").trim() : "";
        } catch (Exception ex) {
            return "";
        }
    }

    public record ResolveResult(String longUrl, String linkOwner, boolean cacheHit) {}
}
