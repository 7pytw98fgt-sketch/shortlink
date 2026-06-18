package com.shortlink.repository;

import com.shortlink.entity.ShortLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ShortLinkRepository extends JpaRepository<ShortLink, Long> {
    @Query("SELECT s FROM ShortLink s WHERE s.shortCode = :shortCode "
            + "AND s.isDeleted = false "
            + "AND (s.expiresAt IS NULL OR s.expiresAt > :now)")
    Optional<ShortLink> findActiveByShortCode(@Param("shortCode") String shortCode,
                                              @Param("now") LocalDateTime now);
    boolean existsByOriginalUrl(String originalUrl);
    Optional<ShortLink> findByOriginalUrl(String originalUrl);
    @Query("SELECT s FROM ShortLink s WHERE s.expiresAt IS NOT NULL "
            + "AND s.isDeleted = false "
            + "AND s.expiresAt > :now AND s.expiresAt <= :threshold")
    List<ShortLink> findExpiringSoon(@Param("now") LocalDateTime now,
                                      @Param("threshold") LocalDateTime threshold);
}
