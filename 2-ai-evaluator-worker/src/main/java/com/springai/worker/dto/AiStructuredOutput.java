package com.springai.worker.dto;

import java.util.List;

public record AiStructuredOutput(
        int matchPercentage,
        List<String> missingKeywords,
        String architecturalFeedback,
        List<String> suggestedInterviewQuestions
) {}
