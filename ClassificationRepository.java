package com.ecovision.repository;

import com.ecovision.entity.ClassificationRecord;
import com.ecovision.entity.EWasteCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClassificationRepository extends JpaRepository<ClassificationRecord, Long> {

    Page<ClassificationRecord> findByPredictedCategory(EWasteCategory category, Pageable pageable);

    @Query("""
            SELECT r FROM ClassificationRecord r
            WHERE (:category IS NULL OR r.predictedCategory = :category)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(r.originalFilename) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(r.categoryDisplayName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(r.topImagenetLabel, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<ClassificationRecord> searchRecords(
            @Param("category") EWasteCategory category,
            @Param("search") String search,
            Pageable pageable);

    @Query("SELECT r.predictedCategory, COUNT(r) FROM ClassificationRecord r GROUP BY r.predictedCategory")
    List<Object[]> countGroupByCategory();

    @Query("SELECT AVG(r.confidenceScore) FROM ClassificationRecord r")
    Double findAverageConfidence();

    @Query("SELECT AVG(r.processingTimeMs) FROM ClassificationRecord r")
    Double findAverageProcessingTimeMs();

    List<ClassificationRecord> findTop5ByOrderByCreatedAtDesc();
}
