package com.example.demo;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.springframework.stereotype.Service;

@Service
public class TimecardService {

    private static final LocalTime STANDARD_START = LocalTime.of(9, 0);
    private static final LocalTime STANDARD_END = LocalTime.of(18, 0);
    private static final int ROUND_UNIT_MINUTES = 15; // 15分単位
    private static final long STANDARD_WORK_MINUTES = 480; // 8時間

    public TimecardResult calculate(LocalDateTime clockIn, LocalDateTime clockOut, int breakMinutes) {
        // 1. 入力チェック（防御的プログラミング）
        if (clockIn == null || clockOut == null) {
            throw new IllegalArgumentException("出勤日時・退勤日時は必須です");
        }
        if (breakMinutes < 0) {
            throw new IllegalArgumentException("休憩時間は0分以上で入力してください");
        }

        // 秒・ナノ秒を切り捨てて分単位に揃える
        LocalDateTime in = clockIn.withSecond(0).withNano(0);
        LocalDateTime out = clockOut.withSecond(0).withNano(0);

        if (out.isBefore(in)) {
            throw new IllegalArgumentException("退勤日時は出勤日時より後にしてください");
        }
        if (!in.toLocalDate().equals(out.toLocalDate())) {
            throw new IllegalArgumentException("日付をまたぐ勤務は対象外です（同一日内で入力してください）");
        }

        // 2. 開始時刻の判定（定時9:00以前なら9:00に丸める）
        LocalDateTime baseStart = LocalDateTime.of(in.toLocalDate(), STANDARD_START);
        LocalDateTime effectiveStart = in.isBefore(baseStart) ? baseStart : in;

        // 3. 終了時刻の判定（定時18:00以降なら15分単位で切り捨て）
        LocalDateTime baseEnd = LocalDateTime.of(in.toLocalDate(), STANDARD_END);
        LocalDateTime effectiveEnd;
        if (out.isAfter(baseEnd)) {
            long extraMinutes = Duration.between(baseEnd, out).toMinutes();
            long roundedExtra = (extraMinutes / ROUND_UNIT_MINUTES) * ROUND_UNIT_MINUTES;
            effectiveEnd = baseEnd.plusMinutes(roundedExtra);
        } else {
            effectiveEnd = out;
        }

        // 4. 拘束時間に対する法定最低休憩時間のチェック（労基法第34条ベース）
        long totalMinutes = Duration.between(effectiveStart, effectiveEnd).toMinutes();
        if (totalMinutes > 480 && breakMinutes < 60) {
            throw new IllegalArgumentException("勤務時間が8時間を超える場合、休憩時間は60分以上必要です");
        }
        if (totalMinutes > 360 && breakMinutes < 45) {
            throw new IllegalArgumentException("勤務時間が6時間を超える場合、休憩時間は45分以上必要です");
        }

        // 5. 実働時間と残業時間の計算
        long actualWorkMinutes = Math.max(0, totalMinutes - breakMinutes);
        long overtimeMinutes = Math.max(0, actualWorkMinutes - STANDARD_WORK_MINUTES);

        return new TimecardResult(effectiveStart, effectiveEnd, actualWorkMinutes, overtimeMinutes);
    }
}
