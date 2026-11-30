package me.twintailedfoxxx.linkshortener.links.service;

import me.twintailedfoxxx.linkshortener.links.entity.Link;
import me.twintailedfoxxx.linkshortener.links.repository.LinkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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
import java.time.Instant;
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

    private final int codeLength;
    private final long redisTtlMinutes;
    private final int maxCollisionRetries;

    public LinkShorteningService(
            StringRedisTemplate redisTemplate,
            LinkRepository linkRepository,
            @Value("${link-shortener.code-length:8}") int codeLength,
            @Value("${link-shortener.redis-ttl-minutes:10}") long redisTtlMinutes,
            @Value("${link-shortener.max-collision-retries:5}") int maxCollisionRetries) {
        this.redisTemplate = redisTemplate;
        this.linkRepository = linkRepository;
        this.codeLength = Math.max(1, codeLength);
        this.redisTtlMinutes = Math.max(1L, redisTtlMinutes);
        this.maxCollisionRetries = Math.max(1, maxCollisionRetries);
    }

    public Link shorten(String longUrl, UUID authorId) {
        return shorten(longUrl, authorId, false, null);
    }

    public Link shorten(String longUrl, UUID authorId, boolean isOneTime) {
        return shorten(longUrl, authorId, isOneTime, null);
    }

    public Link shorten(String url, UUID authorId, Long linkTtlMinutes) {
        return shorten(url, authorId, false, linkTtlMinutes);
    }

    public Optional<Link> findLinkByCode(String code) {
        return linkRepository.findByCode(code);
    }

    public Optional<InternalResolveResult> resolveForRedirect(String code) {
        Optional<Link> opt = findLinkByCode(code);
        if (opt.isEmpty()) {
            return Optional.empty();
        }

        Link link = opt.get();
        Instant now = Instant.now();

        if (link.getExpiresAt() != null && !link.getExpiresAt().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.GONE, "Link has expired");
        }

        if (link.isOneTime()) {
            int updated = linkRepository.consumeOneTime(code, now);
            if (updated == 0) {
                throw new ResponseStatusException(HttpStatus.GONE, "One-time link has already been used");
            }
            return Optional.of(new InternalResolveResult(link.getLongUrl(), true, null));
        }

        Long remainingTtlSeconds = link.getExpiresAt() != null
                ? Math.max(1L, Duration.between(now, link.getExpiresAt()).getSeconds())
                : null;
        return Optional.of(new InternalResolveResult(link.getLongUrl(), false, remainingTtlSeconds));
    }

    public record InternalResolveResult(String longUrl, boolean oneTime, Long remainingTtlSeconds) {}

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

    public Link shorten(String longUrl, UUID authorId, boolean isOneTime, Long linkTtlMinutes) {
        if (authorId == null && (isOneTime || linkTtlMinutes != null)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to create one-time or temporary links.");
        }
        if (linkTtlMinutes != null && linkTtlMinutes <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "TTL must be a positive number");
        }

        Link saved = saveWithRetry(longUrl, authorId, isOneTime, linkTtlMinutes);

        if (redisTemplate != null && !isOneTime) {
            long ttl = Math.min(redisTtlMinutes, (linkTtlMinutes != null ? linkTtlMinutes : redisTtlMinutes));
            try {
                redisTemplate.opsForValue().set("link:" + saved.getCode(), longUrl, Duration.ofMinutes(ttl));
            } catch (Exception ex) {
                logger.warn("Failed to populate cache: {}", ex.getMessage(), ex);
            }
        }

        return saved;
    }

    public Link updateLongUrl(String code, UUID authorId, String newLongUrl) {
        Link link = requireOwnedLink(code, authorId);
        link.setLongUrl(newLongUrl);
        Link saved = linkRepository.save(link);

        if (redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set("link:" + code, newLongUrl, Duration.ofMinutes(redisTtlMinutes));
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
                redisTemplate.delete("link:" + code);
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

    private Link saveWithRetry(String longUrl, UUID authorId, boolean isOneTime, Long linkTtlMinutes) {
        Instant expiresAt = linkTtlMinutes != null
                ? Instant.now().plus(Duration.ofMinutes(linkTtlMinutes))
                : null;

        for (int attempt = 0; attempt < maxCollisionRetries; attempt++) {
            String code = generateCode(codeLength);
            try {
                return linkRepository.save(new Link(code, longUrl, authorId, isOneTime, expiresAt));
            } catch (DataIntegrityViolationException ex) {
                if (attempt == maxCollisionRetries - 1) {
                    throw new IllegalStateException("Failed to generate a unique short code after " + maxCollisionRetries + " attempts", ex);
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
