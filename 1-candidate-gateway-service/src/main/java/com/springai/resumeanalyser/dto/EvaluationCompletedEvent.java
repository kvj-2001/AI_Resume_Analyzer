package com.springai.resumeanalyser.dto;

import java.util.List;

public record EvaluationCompletedEvent(
        String correlationId,
        String status,
        int matchPercentage,
        List<String> missingKeywords,
        String architecturalFeedback,
        List<String> suggestedInterviewQuestions
) {}
