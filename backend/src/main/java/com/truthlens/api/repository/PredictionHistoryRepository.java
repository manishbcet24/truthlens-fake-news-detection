package com.truthlens.api.repository;

import com.truthlens.api.entity.PredictionHistoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.time.Instant;

public interface PredictionHistoryRepository extends JpaRepository<PredictionHistoryEntity, Long> {
    @Query("""
        select p from PredictionHistoryEntity p
        where p.user.id = :userId
          and (:label is null or p.label = :label)
          and (:keyword is null or lower(p.submittedText) like concat('%', lower(:keyword), '%'))
        """)
    Page<PredictionHistoryEntity> searchOwnHistory(
        @Param("userId") Long userId,
        @Param("label") String label,
        @Param("keyword") String keyword,
        Pageable pageable);

    Optional<PredictionHistoryEntity> findByIdAndUser_Id(Long id, Long userId);
    List<PredictionHistoryEntity> findByUser_IdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    @Query("select p.id as id, u.email as userEmail, p.label as label, p.confidence as confidence, p.modelVersion as modelVersion, p.createdAt as createdAt from PredictionHistoryEntity p join p.user u")
    Page<AdminAnalysisProjection> pageAdminAnalyses(Pageable pageable);
    long countByUser_Id(Long userId);
    long countByUser_IdAndLabel(Long userId, String label);

    @Query("select p.label, count(p) from PredictionHistoryEntity p where p.user.id = :userId group by p.label")
    List<Object[]> countOwnByLabel(@Param("userId") Long userId);

    @Query("select p.label, count(p) from PredictionHistoryEntity p group by p.label")
    List<Object[]> countAllByLabel();

    @Query(value = "SELECT CAST(created_at AS DATE) AS day, COUNT(*) AS total, " +
        "SUM(CASE WHEN label = 'REAL' THEN 1 ELSE 0 END) AS real_count, " +
        "SUM(CASE WHEN label = 'FAKE' THEN 1 ELSE 0 END) AS fake_count " +
        "FROM prediction_history WHERE created_at >= :since " +
        "GROUP BY CAST(created_at AS DATE) ORDER BY day ASC", nativeQuery = true)
    List<Object[]> countTrendSince(@Param("since") Instant since);

    @Query("select p from PredictionHistoryEntity p order by p.createdAt desc, p.id desc")
    List<PredictionHistoryEntity> findLatest(Pageable pageable);
}
