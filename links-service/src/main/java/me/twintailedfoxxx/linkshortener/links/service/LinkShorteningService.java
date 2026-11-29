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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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

    public Link shorten(String longUrl, UUID authorId) {
        return shorten(longUrl, authorId, LINK_TTL_MINS);
    }

    public Optional<Link> findLinkByCode(String code) {
        return linkRepository.findByCode(code);
    }

    public Optional<String> findLongUrlByCode(String code) {
        return findLinkByCode(code).map(Link::getLongUrl);
    }

    public Page<Link> findAllLinks(int page, int size) {
        return linkRepository.findAll(pageRequest(page, size));
    }

    public Page<Link> findAllLinksByAuthorId(UUID authorId, int page, int size) {
        return linkRepository.findByAuthorId(authorId, pageRequest(page, size));
    }

    public List<String> findCodesByAuthorId(UUID authorId) {
        return linkRepository.findCodesByAuthorId(authorId);
    }

    public Link updateLongUrl(String code, UUID authorId, String newLongUrl) {
        Link link = requireOwnedLink(code, authorId);
        link.setLongUrl(newLongUrl);
        Link saved = linkRepository.save(link);

        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set("link:" + code, newLongUrl, Duration.ofMinutes(LINK_TTL_MINS));
            } catch (Exception ex) {
                logger.warn("Failed to update Redis cache for {}: {}", code, ex.getMessage(), ex);
            }
        }
        return saved;
    }

    public void deleteLink(String code, UUID authorId) {
        Link link = requireOwnedLink(code, authorId);
        linkRepository.delete(link);

        if (redisTemplate != null) {
            try {
                redisTemplate.delete(List.of("link:" + code, "link:owner:" + code));
            } catch (Exception ex) {
                logger.warn("Failed to evict Redis cache for {}: {}", code, ex.getMessage(), ex);
            }
        }
    }

    private Link requireOwnedLink(String code, UUID authorId) {
        Link link = linkRepository.findByCode(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Link not found"));
        if (authorId == null || !authorId.equals(link.getAuthorId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this link");
        }
        return link;
    }

    private PageRequest pageRequest(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private Link shorten(String longUrl, UUID authorId, long ttl) {
        Link saved = saveWithRetry(longUrl, authorId);

        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set("link:" + saved.getCode(), longUrl, Duration.ofMinutes(ttl));
                if (authorId != null) {
                    redisTemplate.opsForValue().set("link:owner:" + saved.getCode(), authorId.toString(), Duration.ofMinutes(ttl));
                }
            } catch (Exception ex) {
                logger.warn("Failed to populate cache: {}", ex.getMessage(), ex);
            }
        }

        return saved;
    }

    private Link saveWithRetry(String longUrl, UUID authorId) {
        for (int attempt = 0; attempt < MAX_COLLISION_RETRIES; attempt++) {
            String code = generateCode(CODE_LENGTH);
            try {
                return linkRepository.save(new Link(code, longUrl, authorId));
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
