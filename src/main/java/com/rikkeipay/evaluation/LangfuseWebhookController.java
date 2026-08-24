package com.rikkeipay.evaluation;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Bài 5 - Bước (4)(5) trong sơ đồ luồng: nhận Webhook trace.created từ Langfuse.
 *
 * Khi một trace mới được ingest, Langfuse POST sự kiện tới endpoint này. Ta xác thực
 * chữ ký, lấy traceId rồi giao cho LlmJudgeService chấm điểm bất đồng bộ (không chặn
 * response trả về cho Langfuse).
 */
@RestController
public class LangfuseWebhookController {

    private final LlmJudgeService judgeService;

    public LangfuseWebhookController(LlmJudgeService judgeService) {
        this.judgeService = judgeService;
    }

    @PostMapping("/webhooks/langfuse/trace-created")
    public ResponseEntity<Void> onTraceCreated(
            @RequestHeader(value = "x-langfuse-signature", required = false) String signature,
            @RequestBody Map<String, Object> payload) {

        // 1) Xác thực chữ ký webhook để tránh giả mạo (bỏ qua chi tiết HMAC ở đây).
        if (!isValidSignature(signature, payload)) {
            return ResponseEntity.status(401).build();
        }

        // 2) Lấy traceId từ payload. Cấu trúc tuỳ version Langfuse.
        String traceId = extractTraceId(payload);
        if (traceId == null) {
            return ResponseEntity.badRequest().build();
        }

        // 3) Chấm điểm BẤT ĐỒNG BỘ -> trả 200 ngay để Langfuse không phải chờ Judge.
        judgeService.evaluateAsync(traceId);

        return ResponseEntity.ok().build();
    }

    private boolean isValidSignature(String signature, Map<String, Object> payload) {
        // TODO: tính HMAC-SHA256 của raw body với webhook secret rồi so khớp với signature.
        return signature != null && !signature.isBlank();
    }

    @SuppressWarnings("unchecked")
    private String extractTraceId(Map<String, Object> payload) {
        Object data = payload.get("data");
        if (data instanceof Map<?, ?> m && m.get("id") instanceof String id) {
            return id;
        }
        return (String) payload.get("traceId");
    }
}
