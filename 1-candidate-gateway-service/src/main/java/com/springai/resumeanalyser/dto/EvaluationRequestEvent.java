package com.springai.resumeanalyser.dto;

public record EvaluationRequestEvent(
        String correlationId,
        String resumeText,
        String jobDescription
) {}
