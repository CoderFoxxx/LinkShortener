package me.twintailedfoxxx.linkshortener.links.controller;

import me.twintailedfoxxx.linkshortener.links.entity.Link;
import me.twintailedfoxxx.linkshortener.links.service.LinkShorteningService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
public class LinkShorteningController {
    private final LinkShorteningService linkShorteningService;

    public LinkShorteningController(LinkShorteningService linkShorteningService) {
        this.linkShorteningService = linkShorteningService;
    }

    @PostMapping("/shorten")
    public ResponseEntity<String> shorten(@RequestParam("longUrl") String longUrl,
                                          @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        String validationError = validateUrl(longUrl);
        if (validationError != null) {
            return ResponseEntity.badRequest().body(validationError);
        }

        Link link = linkShorteningService.shorten(longUrl.trim(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(link.getCode());
    }

    @GetMapping("/api/links")
    public PagedLinksResponse listLinks(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestHeader(value = "X-User-Id") UUID authorId) {
        Page<Link> result = linkShorteningService.findAllLinksByAuthorId(authorId, page, size);
        List<LinkSummary> items = result.getContent().stream()
                .map(link -> new LinkSummary(link.getCode(), link.getLongUrl(), link.getAuthorId(), link.getCreatedAt()))
                .toList();

        return new PagedLinksResponse(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @PatchMapping("/api/links/{code}")
    public ResponseEntity<?> updateLink(
            @PathVariable("code") String code,
            @RequestHeader("X-User-Id") UUID authorId,
            @RequestBody UpdateLinkRequest request) {
        String longUrl = request != null ? request.longUrl() : null;
        String validationError = validateUrl(longUrl);
        if (validationError != null) {
            return ResponseEntity.badRequest().body(validationError);
        }

        Link updated = linkShorteningService.updateLongUrl(code, authorId, longUrl.trim());
        return ResponseEntity.ok(new LinkSummary(updated.getCode(), updated.getLongUrl(), updated.getAuthorId(), updated.getCreatedAt()));
    }

    @DeleteMapping("/api/links/{code}")
    public ResponseEntity<Void> deleteLink(
            @PathVariable("code") String code,
            @RequestHeader("X-User-Id") UUID authorId) {
        linkShorteningService.deleteLink(code, authorId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/internal/links/{code}")
    public ResponseEntity<String> getLink(@PathVariable("code") String code) {
        return linkShorteningService.findLongUrlByCode(code)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/internal/links/{code}/owner")
    public ResponseEntity<UUID> getLinkOwner(@PathVariable("code") String code) {
        return linkShorteningService.findLinkByCode(code)
                .map(Link::getAuthorId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/internal/links/author/{authorId}")
    public List<String> getAuthorCodes(@PathVariable("authorId") UUID authorId) {
        return linkShorteningService.findCodesByAuthorId(authorId);
    }

    private String validateUrl(String longUrl) {
        if (longUrl == null || longUrl.isBlank()) {
            return "URL cannot be empty.";
        }

        URI uri;
        try {
            uri = URI.create(longUrl.trim());
        } catch (IllegalArgumentException e) {
            return "URL syntax is invalid.";
        }
        String scheme = uri.getScheme();
        if (scheme == null) {
            return "URL must start with http:// or https://.";
        }
        if (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https")) {
            return "Only http:// and https:// URLs are supported.";
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            return "URL is missing a domain name.";
        }

        return null;
    }

    public record UpdateLinkRequest(String longUrl) {}
    public record LinkSummary(String code, String longUrl, UUID authorId, Instant createdAt) {}
    public record PagedLinksResponse(List<LinkSummary> content, int page, int size, long totalElements, int totalPages) {}
}
