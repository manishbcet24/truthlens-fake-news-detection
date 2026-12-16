package com.truthlens.api.repository;

import com.truthlens.api.entity.ModelMetricsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ModelMetricsRepository extends JpaRepository<ModelMetricsEntity, Long> {
    Optional<ModelMetricsEntity> findByModelVersion(String modelVersion);
    List<ModelMetricsEntity> findAllByOrderByEvaluatedAtDesc();
}
