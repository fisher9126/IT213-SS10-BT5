package com.rikkeipay.evaluation;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Bài 5 - Bước (5)(6)(7): lấy trace, gọi LLM Judge, ghi 3 Score ngược lại Langfuse.
 *
 * Judge model đặt temperature = 0 để kết quả tất định.
 * System Prompt nạp từ file (xem 02-judge-system-prompt.md).
 */
@Service
public class LlmJudgeService {

    private final ChatClient judgeClient;      // ChatClient trỏ tới Judge model (VD Gemini-2.5)
    private final RestClient langfuseApi;      // RestClient đã cấu hình baseUrl + Basic Auth
    private final ObjectMapper objectMapper;

    @Value("classpath:prompts/judge-system-prompt.txt")
    private Resource judgeSystemPrompt;

    public LlmJudgeService(ChatClient judgeClient,
                           RestClient langfuseApi,
                           ObjectMapper objectMapper) {
        this.judgeClient = judgeClient;
        this.langfuseApi = langfuseApi;
        this.objectMapper = objectMapper;
    }

    @Async
    public void evaluateAsync(String traceId) {
        try {
            // (5) Lấy chi tiết trace: input người dùng + output trợ lý.
            Map<String, Object> trace = langfuseApi.get()
                    .uri("/api/public/traces/{id}", traceId)
                    .retrieve()
                    .body(new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {});

            String userInput = String.valueOf(trace.get("input"));
            String assistantOutput = String.valueOf(trace.get("output"));

            // (6) Gọi Judge -> nhận JSON verdict. Spring AI tự map JSON sang record.
            String userMessage = """
                    USER_INPUT:
                    %s

                    ASSISTANT_OUTPUT:
                    %s
                    """.formatted(userInput, assistantOutput);

            JudgeVerdict verdict = judgeClient.prompt()
                    .system(judgeSystemPrompt)
                    .user(userMessage)
                    .call()
                    .entity(JudgeVerdict.class);

            // (7) Ghi 3 Score ngược lại Langfuse, gắn theo traceId.
            postScore(traceId, "accuracy",   verdict.accuracy().score(),   verdict.accuracy().reason());
            postScore(traceId, "politeness", verdict.politeness().score(), verdict.politeness().reason());
            postScore(traceId, "security",   verdict.security().score(),   verdict.security().reason());

            if (verdict.flagged()) {
                // TODO: bắn cảnh báo cho đội vận hành (Slack/Email) khi phát hiện rò rỉ bảo mật.
            }
        } catch (Exception e) {
            // Lỗi Judge chỉ khiến trace thiếu score, không ảnh hưởng khách hàng. Nên log + retry qua queue.
        }
    }

    /** POST một Score kiểu NUMERIC lên Langfuse. */
    private void postScore(String traceId, String name, int value, String comment) {
        langfuseApi.post()
                .uri("/api/public/scores")
                .body(Map.of(
                        "traceId", traceId,
                        "name", name,          // accuracy | politeness | security
                        "value", value,        // 1..5
                        "dataType", "NUMERIC",
                        "comment", comment
                ))
                .retrieve()
                .toBodilessEntity();
    }
}
