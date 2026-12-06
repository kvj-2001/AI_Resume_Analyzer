package com.springai.worker.dto;

public record EvaluationRequestEvent(
        String correlationId,
        String resumeText,
        String jobDescription
) {}
