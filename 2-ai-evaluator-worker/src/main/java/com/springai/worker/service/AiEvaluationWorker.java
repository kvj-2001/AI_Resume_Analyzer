package com.springai.worker.service;

import com.springai.worker.dto.AiStructuredOutput;
import com.springai.worker.dto.EvaluationCompletedEvent;
import com.springai.worker.dto.EvaluationRequestEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.retrytopic.DltStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class AiEvaluationWorker {

    private final ChatClient chatClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private static final String RESULT_TOPIC = "resume-eval-results";

    public AiEvaluationWorker(ChatClient.Builder chatClientBuilder, KafkaTemplate<String, Object> kafkaTemplate) {
        this.chatClient = chatClientBuilder.build();
        this.kafkaTemplate = kafkaTemplate;
    }

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 2000, multiplier = 2.0),
            dltStrategy = DltStrategy.FAIL_ON_ERROR
    )
    @KafkaListener(topics = "resume-eval-requests", groupId = "ai-worker-consumer-group")
    public void processEvaluationRequest(EvaluationRequestEvent request) {
        log.info("[Kafka -> Port 8081] Consumed EvaluationRequestEvent for correlationId={}", request.correlationId());

        AiStructuredOutput aiOutput = chatClient.prompt()
                .system("""
                        You are a Senior Staff Backend Interviewer at a top product-based technology company.
                        Analyze the candidate's Resume against the target Job Description.
                        Return:
                        1. matchPercentage (integer from 0 to 100)
                        2. missingKeywords (list of critical missing skills/tools from the JD)
                        3. architecturalFeedback (specific advice to make their project descriptions stronger)
                        4. suggestedInterviewQuestions (3 deep technical/system-design questions based on their resume)
                        """)
                .user("CANDIDATE RESUME:\n" + request.resumeText() + "\n\nTARGET JOB DESCRIPTION:\n" + request.jobDescription())
                .call()
                .entity(AiStructuredOutput.class);

        EvaluationCompletedEvent completedEvent = new EvaluationCompletedEvent(
                request.correlationId(),
                "COMPLETED",
                aiOutput.matchPercentage(),
                aiOutput.missingKeywords(),
                aiOutput.architecturalFeedback(),
                aiOutput.suggestedInterviewQuestions()
        );

        kafkaTemplate.send(RESULT_TOPIC, request.correlationId(), completedEvent);
        log.info("[Port 8081 -> Kafka] Published EvaluationCompletedEvent back to Port 8080 for correlationId={}", request.correlationId());
    }

    @DltHandler
    public void handleDeadLetterQueue(
            EvaluationRequestEvent failedRequest,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String dltTopic) {

        log.error("[Port 8081 DLT] Message routed to Dead Letter Topic {} for correlationId={}", dltTopic, failedRequest.correlationId());

        EvaluationCompletedEvent failedEvent = new EvaluationCompletedEvent(
                failedRequest.correlationId(),
                "FAILED",
                0,
                List.of("Check GEMINI_API_KEY configuration in Port 8081"),
                "AI evaluation failed after 3 exponential backoff attempts and was moved to the Dead Letter Topic (" + dltTopic + ").",
                List.of()
        );

        kafkaTemplate.send(RESULT_TOPIC, failedRequest.correlationId(), failedEvent);
    }
}
