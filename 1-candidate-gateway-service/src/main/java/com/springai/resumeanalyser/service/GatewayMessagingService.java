package com.springai.resumeanalyser.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.springai.resumeanalyser.dto.EvaluationCompletedEvent;
import com.springai.resumeanalyser.dto.EvaluationRequestEvent;
import com.springai.resumeanalyser.entity.ResumeEvaluationEntity;
import com.springai.resumeanalyser.repository.EvaluationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class GatewayMessagingService {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final EvaluationRepository repository;
    private final ObjectMapper objectMapper;

    private static final String REQUEST_TOPIC = "resume-eval-requests";
    private static final String RESULT_TOPIC = "resume-eval-results";

    public String submitResumeForEvaluation(MultipartFile pdfFile, String jobDescription) throws Exception {
        String correlationId = UUID.randomUUID().toString();

        String resumeText;
        try (PDDocument document = Loader.loadPDF(pdfFile.getBytes())) {
            resumeText = new PDFTextStripper().getText(document);
        }

        ResumeEvaluationEntity entity = ResumeEvaluationEntity.builder()
                .correlationId(correlationId)
                .fileName(pdfFile.getOriginalFilename() != null ? pdfFile.getOriginalFilename() : "resume.pdf")
                .status("PENDING")
                .createdAt(LocalDateTime.now())
                .build();
        repository.save(entity);

        EvaluationRequestEvent event = new EvaluationRequestEvent(correlationId, resumeText, jobDescription);
        kafkaTemplate.send(REQUEST_TOPIC, correlationId, event);
        log.info("[Port 8080 -> Kafka] Published EvaluationRequestEvent for correlationId={}", correlationId);

        return correlationId;
    }

    @KafkaListener(topics = RESULT_TOPIC, groupId = "gateway-consumer-group")
    public void consumeEvaluationResult(EvaluationCompletedEvent result) {
        log.info("[Kafka -> Port 8080] Consumed EvaluationCompletedEvent from Port 8081 for correlationId={}", result.correlationId());

        repository.findById(result.correlationId()).ifPresent(entity -> {
            if ("COMPLETED".equals(entity.getStatus())) {
                log.warn("[Port 8080] Idempotency guard skipped duplicate message for correlationId={}", result.correlationId());
                return;
            }

            try {
                entity.setStatus(result.status());
                entity.setMatchPercentage(result.matchPercentage());
                entity.setArchitecturalFeedback(result.architecturalFeedback());
                entity.setMissingKeywordsJson(objectMapper.writeValueAsString(result.missingKeywords()));
                entity.setInterviewQuestionsJson(objectMapper.writeValueAsString(result.suggestedInterviewQuestions()));
                entity.setCompletedAt(LocalDateTime.now());
                repository.save(entity);
                log.info("[Port 8080] Updated MySQL state to {} for correlationId={}", result.status(), result.correlationId());
            } catch (Exception e) {
                log.error("[Port 8080] Failed to persist evaluation result", e);
            }
        });
    }
}
