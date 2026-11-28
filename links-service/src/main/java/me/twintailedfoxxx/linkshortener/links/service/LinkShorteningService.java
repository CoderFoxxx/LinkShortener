package me.twintailedfoxxx.linkshortener.links.service;

import me.twintailedfoxxx.linkshortener.links.entity.Link;
import me.twintailedfoxxx.linkshortener.links.repository.LinkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Optional;

@Service
public class LinkShorteningService {
    private final Logger logger = LoggerFactory.getLogger(LinkShorteningService.class);
    private final StringRedisTemplate redisTemplate;
    private final LinkRepository linkRepository;

    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int CODE_LENGTH = 8;
    private static final long LINK_TTL_MINS = 10;
    private static final int MAX_COLLISION_RETRIES = 5;

    public LinkShorteningService(StringRedisTemplate redisTemplate,
                                 LinkRepository linkRepository) {
        this.redisTemplate = redisTemplate;
        this.linkRepository = linkRepository;
    }

    public Link shorten(String longUrl) {
        return shorten(longUrl, LINK_TTL_MINS);
    }

    public Optional<String> findLongUrlByCode(String code) {
        return linkRepository.findByCode(code).map(Link::getLongUrl);
    }

    public Page<Link> findAllLinks(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        return linkRepository.findAll(PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    private Link shorten(String longUrl, long ttl) {
        Link saved = saveWithRetry(longUrl);

        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set("link:" + saved.getCode(), longUrl, Duration.ofMinutes(ttl));
            } catch (Exception ex) {
                logger.warn("Failed to populate cache: {}", ex.getMessage(), ex);
            }
        }

        return saved;
    }

    private Link saveWithRetry(String longUrl) {
        for (int attempt = 0; attempt < MAX_COLLISION_RETRIES; attempt++) {
            String code = generateCode(CODE_LENGTH);
            try {
                return linkRepository.save(new Link(code, longUrl));
            } catch (DataIntegrityViolationException ex) {
                if (attempt == MAX_COLLISION_RETRIES - 1) {
                    throw new IllegalStateException("Failed to generate a unique short code after " + MAX_COLLISION_RETRIES + " attempts", ex);
                }
            }
        }
        throw new IllegalStateException("Unreachable");
    }

    private String generateCode(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
