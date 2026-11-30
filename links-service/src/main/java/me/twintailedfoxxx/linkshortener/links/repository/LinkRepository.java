package me.twintailedfoxxx.linkshortener.links.repository;

import jakarta.transaction.Transactional;
import me.twintailedfoxxx.linkshortener.links.entity.Link;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LinkRepository extends JpaRepository<Link, Long> {
    Optional<Link> findByCode(String code);
    Optional<Link> findByLongUrl(String longUrl);
    Page<Link> findByAuthorId(UUID authorId, Pageable pageable);

    @Query("SELECT l.code FROM Link l WHERE l.authorId = ?1")
    List<String> findCodesByAuthorId(UUID authorId);

    @Modifying
    @Transactional
    @Query("UPDATE Link l SET l.lastUsedAt = :now WHERE l.code = :code AND l.lastUsedAt IS NULL AND (l.expiresAt IS NULL OR l.expiresAt > :now)")
    int consumeOneTime(@Param("code") String code, @Param("now") Instant now);
}
