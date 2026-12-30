package com.example.demo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class TimecardServiceTest {

    private TimecardService service;

    @BeforeEach
    void setUp() {
        service = new TimecardService();
    }

    private static LocalDateTime dt(int day, int hour, int minute) {
        return LocalDateTime.of(2026, 12, day, hour, minute);
    }

    @ParameterizedTest
    @MethodSource("clockInCases")
    @DisplayName("開始時刻の境界値：9:00以前は9:00丸め、9:00より後は打刻通りになること")
    void testEffectiveStart(LocalDateTime clockIn, LocalDateTime expectedStart) {
        TimecardResult result = service.calculate(clockIn, dt(30, 18, 0), 60);
        assertEquals(expectedStart, result.getEffectiveStart());
    }

    static Stream<Arguments> clockInCases() {
        return Stream.of(
                Arguments.of(dt(30, 8, 59), dt(30, 9, 0)),
                Arguments.of(dt(30, 9, 0), dt(30, 9, 0)),
                Arguments.of(dt(30, 9, 1), dt(30, 9, 1)),
                Arguments.of(dt(30, 10, 0), dt(30, 10, 0))
        );
    }

    @ParameterizedTest
    @MethodSource("clockOutCases")
    @DisplayName("終了時刻の境界値：18:00以前は打刻通り、18:00以降は15分単位で切り捨てられること")
    void testEffectiveEnd(LocalDateTime clockOut, LocalDateTime expectedEnd) {
        TimecardResult result = service.calculate(dt(30, 9, 0), clockOut, 60);
        assertEquals(expectedEnd, result.getEffectiveEnd());
    }

    static Stream<Arguments> clockOutCases() {
        return Stream.of(
                Arguments.of(dt(30, 17, 59), dt(30, 17, 59)),
                Arguments.of(dt(30, 18, 0), dt(30, 18, 0)),
                Arguments.of(dt(30, 18, 1), dt(30, 18, 0)),
                Arguments.of(dt(30, 18, 14), dt(30, 18, 0)),
                Arguments.of(dt(30, 18, 15), dt(30, 18, 15)),
                Arguments.of(dt(30, 18, 29), dt(30, 18, 15)),
                Arguments.of(dt(30, 18, 30), dt(30, 18, 30)),
                Arguments.of(dt(30, 18, 44), dt(30, 18, 30)),
                Arguments.of(dt(30, 18, 45), dt(30, 18, 45)),
                Arguments.of(dt(30, 18, 59), dt(30, 18, 45)),
                Arguments.of(dt(30, 19, 0), dt(30, 19, 0))
        );
    }

    @ParameterizedTest
    @MethodSource("workTimeCases")
    @DisplayName("実働時間・残業時間の計算および境界値（479分/480分/481分・下限0分）")
    void testWorkMinutes(LocalDateTime clockIn, LocalDateTime clockOut, int breakMinutes,
                         long expectedActual, long expectedOvertime) {
        TimecardResult result = service.calculate(clockIn, clockOut, breakMinutes);
        assertAll(
                () -> assertEquals(expectedActual, result.getActualWorkMinutes()),
                () -> assertEquals(expectedOvertime, result.getOvertimeMinutes())
        );
    }

    static Stream<Arguments> workTimeCases() {
        return Stream.of(
                Arguments.of(dt(30, 9, 0), dt(30, 18, 0), 60, 480L, 0L),   // 定時ぴったり
                Arguments.of(dt(30, 9, 1), dt(30, 18, 0), 60, 479L, 0L),   // 479分（残業なし）
                Arguments.of(dt(30, 9, 0), dt(30, 18, 0), 59, 481L, 1L),   // 481分（残業1分）
                Arguments.of(dt(30, 9, 0), dt(30, 18, 15), 60, 495L, 15L), // 残業15分
                Arguments.of(dt(30, 10, 0), dt(30, 18, 30), 60, 450L, 0L), // 遅刻＋18時以降退勤（残業0）
                Arguments.of(dt(30, 9, 0), dt(30, 18, 0), 0, 540L, 60L),   // 休憩なし
                Arguments.of(dt(30, 9, 0), dt(30, 18, 0), 600, 0L, 0L),    // 休憩超過（0分ガード）
                Arguments.of(dt(30, 12, 0), dt(30, 12, 0), 0, 0L, 0L)      // 出退勤同時刻
        );
    }

    @Test
    @DisplayName("秒・ナノ秒は切り捨てられて計算されること")
    void testTruncateSecondsAndNanos() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 9, 0, 59, 999_999_999);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 18, 15, 59, 999_999_999);

        TimecardResult result = service.calculate(clockIn, clockOut, 60);

        assertAll(
                () -> assertEquals(dt(30, 9, 0), result.getEffectiveStart()),
                () -> assertEquals(dt(30, 18, 15), result.getEffectiveEnd()),
                () -> assertEquals(495L, result.getActualWorkMinutes()),
                () -> assertEquals(15L, result.getOvertimeMinutes())
        );
    }

    @Test
    @DisplayName("異常系：null・逆転入力・負の休憩時間・日付またぎはIllegalArgumentExceptionになること")
    void testInvalidInputs() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> service.calculate(null, dt(30, 18, 0), 60)),
                () -> assertThrows(IllegalArgumentException.class, () -> service.calculate(dt(30, 9, 0), null, 60)),
                () -> assertThrows(IllegalArgumentException.class, () -> service.calculate(dt(30, 9, 0), dt(30, 18, 0), -1)),
                () -> assertThrows(IllegalArgumentException.class, () -> service.calculate(dt(30, 18, 0), dt(30, 9, 0), 60)),
                () -> assertThrows(IllegalArgumentException.class, () -> service.calculate(dt(30, 17, 0), dt(31, 1, 0), 60))
        );
    }
}
