package com.shortlink.repository;

import com.shortlink.entity.ClickRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ClickRecordRepository extends JpaRepository<ClickRecord, Long> {
    long countByShortCode(String shortCode);
    @Query("SELECT COUNT(c) FROM ClickRecord c WHERE c.shortCode = :shortCode "
            + "AND c.clickedAt >= :start AND c.clickedAt < :end")
    long countByShortCodeAndTimeRange(@Param("shortCode") String shortCode,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);
    List<ClickRecord> findTop10ByShortCodeOrderByClickedAtDesc(String shortCode);
}
