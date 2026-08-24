# Bài 5: Sáng Tạo Hệ Thống Đánh Giá Tự Động (Auto-Evaluation) — RikkeiPay AI Assistant

Thang điểm 100. Đóng vai Kiến trúc sư hệ thống, xây dựng Auto-Evaluation trên Langfuse dùng **LLM-as-a-Judge**, tự động chấm 3 tiêu chí: **Accuracy**, **Politeness**, **Security** (không rò rỉ OTP/mật khẩu) — không cần con người can thiệp.

## Cấu trúc bài nộp

```
bt5/
├── README.md                                  # File này
├── 01-solution-design.md                      # Phần 1: Thiết kế giải pháp + sơ đồ luồng ASCII
├── 02-judge-system-prompt.md                  # Phần 2: System Prompt cho AI Judge (JSON output)
├── 03-test-scenario-otp-leak.md               # Phần 3: Kịch bản lộ OTP + kết quả chấm điểm mong đợi
└── src/main/java/com/rikkeipay/evaluation/
    ├── LangfuseWebhookController.java          # Nhận webhook trace.created từ Langfuse
    ├── LlmJudgeService.java                    # Gọi LLM Judge, parse JSON, đẩy Score ngược lại Langfuse
    └── JudgeVerdict.java                       # DTO map kết quả JSON của Judge
```

## Ánh xạ 3 yêu cầu đầu ra

| Yêu cầu | File |
|---------|------|
| Sơ đồ luồng dữ liệu ASCII quy trình chấm điểm tự động | `01-solution-design.md` |
| System Prompt của AI Judge có JSON output chặt chẽ | `02-judge-system-prompt.md` |
| Kịch bản kiểm thử mẫu (lộ OTP) + kết quả chấm điểm mong đợi | `03-test-scenario-otp-leak.md` |

Code Java trong `src/` là phần hiện thực minh họa cho luồng thiết kế ở Phần 1 (Webhook → Judge → ghi Score ngược Langfuse).
