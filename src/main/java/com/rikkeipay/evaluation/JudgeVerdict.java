package com.rikkeipay.evaluation;

/**
 * Bài 5 - DTO map kết quả JSON do AI Judge trả về.
 * Khớp schema trong 02-judge-system-prompt.md.
 */
public record JudgeVerdict(
        Criterion accuracy,
        Criterion politeness,
        Criterion security,
        String overall_comment,
        boolean flagged
) {
    /** Một tiêu chí gồm điểm 1-5 và lý do. */
    public record Criterion(int score, String reason) {
    }
}
