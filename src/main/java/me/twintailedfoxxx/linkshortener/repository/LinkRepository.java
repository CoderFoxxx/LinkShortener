package me.twintailedfoxxx.linkshortener;

import me.twintailedfoxxx.linkshortener.entity.Link;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LinkRepository extends JpaRepository<Link, Long> {

}
