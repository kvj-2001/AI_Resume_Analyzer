package com.springai.resumeanalyser.repository;

import com.springai.resumeanalyser.entity.ResumeEvaluationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvaluationRepository extends JpaRepository<ResumeEvaluationEntity, String> {
}
