package com.springai.resumeanalyser.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "resume_evaluations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeEvaluationEntity {

    @Id
    @Column(length = 64, nullable = false, unique = true)
    private String correlationId;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String status; // PENDING, COMPLETED, FAILED

    private int matchPercentage;

    @Column(columnDefinition = "TEXT")
    private String missingKeywordsJson;

    @Column(columnDefinition = "TEXT")
    private String architecturalFeedback;

    @Column(columnDefinition = "TEXT")
    private String interviewQuestionsJson;

    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
