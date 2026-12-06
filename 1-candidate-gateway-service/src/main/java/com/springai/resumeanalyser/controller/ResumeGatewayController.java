package com.springai.resumeanalyser.controller;

import com.springai.resumeanalyser.entity.ResumeEvaluationEntity;
import com.springai.resumeanalyser.repository.EvaluationRepository;
import com.springai.resumeanalyser.service.GatewayMessagingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/resumes")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class ResumeGatewayController {

    private final GatewayMessagingService messagingService;
    private final EvaluationRepository repository;

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadResume(
            @RequestParam("file") MultipartFile file,
            @RequestParam("jobDescription") String jobDescription) throws Exception {

        String correlationId = messagingService.submitResumeForEvaluation(file, jobDescription);
        return ResponseEntity.accepted().body(Map.of(
                "correlationId", correlationId,
                "status", "PENDING",
                "message", "Resume queued in Kafka for asynchronous AI evaluation"
        ));
    }

    @GetMapping("/status/{correlationId}")
    public ResponseEntity<ResumeEvaluationEntity> getStatus(@PathVariable String correlationId) {
        return repository.findById(correlationId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
