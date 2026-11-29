package me.twintailedfoxxx.linkshortener.links.repository;

import me.twintailedfoxxx.linkshortener.links.entity.Link;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LinkRepository extends JpaRepository<Link, Long> {
    Optional<Link> findByCode(String code);
    Optional<Link> findByLongUrl(String longUrl);
    Page<Link> findByAuthorId(UUID authorId, Pageable pageable);

    @Query("SELECT l.code FROM Link l WHERE l.authorId = ?1")
    List<String> findCodesByAuthorId(UUID authorId);
}
