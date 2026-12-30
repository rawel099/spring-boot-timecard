package com.example.demo;

import java.time.LocalDateTime;

public class TimecardResult {
    private LocalDateTime effectiveStart; // 計算上の開始時刻
    private LocalDateTime effectiveEnd;   // 計算上の終了時刻
    private long actualWorkMinutes;       // 実働時間（分）
    private long overtimeMinutes;         // 残業時間（分）

    public TimecardResult(LocalDateTime effectiveStart, LocalDateTime effectiveEnd, long actualWorkMinutes, long overtimeMinutes) {
        this.effectiveStart = effectiveStart;
        this.effectiveEnd = effectiveEnd;
        this.actualWorkMinutes = actualWorkMinutes;
        this.overtimeMinutes = overtimeMinutes;
    }

    // Getter
    public LocalDateTime getEffectiveStart() { return effectiveStart; }
    public LocalDateTime getEffectiveEnd() { return effectiveEnd; }
    public long getActualWorkMinutes() { return actualWorkMinutes; }
    public long getOvertimeMinutes() { return overtimeMinutes; }
}
