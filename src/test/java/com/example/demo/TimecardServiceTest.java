package com.example.demo;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TimecardServiceTest {

    private TimecardService timecardService;

    @BeforeEach
    void setUp() {
        timecardService = new TimecardService();
    }

    @Test
    @DisplayName("定時ぴったり（9:00〜18:00、休憩60分）の場合、実働480分・残業0分になること")
    void testStandardWorkHours() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 9, 0);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 18, 0);

        TimecardResult result = timecardService.calculate(clockIn, clockOut, 60);

        assertEquals(LocalDateTime.of(2026, 12, 30, 9, 0), result.getEffectiveStart());
        assertEquals(LocalDateTime.of(2026, 12, 30, 18, 0), result.getEffectiveEnd());
        assertEquals(480, result.getActualWorkMinutes());
        assertEquals(0, result.getOvertimeMinutes());
    }

    @Test
    @DisplayName("早出（8:30出勤）の場合、開始時刻は9:00に丸められること")
    void testEarlyClockInRoundedToStandardStart() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 8, 30);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 18, 0);

        TimecardResult result = timecardService.calculate(clockIn, clockOut, 60);

        assertEquals(LocalDateTime.of(2026, 12, 30, 9, 0), result.getEffectiveStart());
        assertEquals(480, result.getActualWorkMinutes());
        assertEquals(0, result.getOvertimeMinutes());
    }

    @Test
    @DisplayName("遅刻（9:15出勤）の場合、打刻時刻がそのまま開始時刻になること")
    void testLateClockIn() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 9, 15);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 18, 0);

        TimecardResult result = timecardService.calculate(clockIn, clockOut, 60);

        assertEquals(LocalDateTime.of(2026, 12, 30, 9, 15), result.getEffectiveStart());
        assertEquals(465, result.getActualWorkMinutes());
        assertEquals(0, result.getOvertimeMinutes());
    }

    @Test
    @DisplayName("早退（17:30退勤）の場合、打刻時刻がそのまま終了時刻になること")
    void testEarlyClockOut() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 9, 0);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 17, 30);

        TimecardResult result = timecardService.calculate(clockIn, clockOut, 60);

        assertEquals(LocalDateTime.of(2026, 12, 30, 17, 30), result.getEffectiveEnd());
        assertEquals(450, result.getActualWorkMinutes());
        assertEquals(0, result.getOvertimeMinutes());
    }

    @Test
    @DisplayName("残業15分未満（18:14退勤）の場合、18:00に切り捨てられること")
    void testOvertimeLessThan15MinutesTruncated() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 9, 0);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 18, 14);

        TimecardResult result = timecardService.calculate(clockIn, clockOut, 60);

        assertEquals(LocalDateTime.of(2026, 12, 30, 18, 0), result.getEffectiveEnd());
        assertEquals(480, result.getActualWorkMinutes());
        assertEquals(0, result.getOvertimeMinutes());
    }

    @Test
    @DisplayName("残業15分以上30分未満（18:29退勤）の場合、18:15に切り捨てられ残業15分になること")
    void testOvertime15MinutesBoundary() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 9, 0);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 18, 29);

        TimecardResult result = timecardService.calculate(clockIn, clockOut, 60);

        assertEquals(LocalDateTime.of(2026, 12, 30, 18, 15), result.getEffectiveEnd());
        assertEquals(495, result.getActualWorkMinutes());
        assertEquals(15, result.getOvertimeMinutes());
    }

    @Test
    @DisplayName("秒・ナノ秒は切り捨てられて計算されること")
    void testSecondsAndNanosIgnored() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 9, 0, 59, 999);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 18, 15, 59, 999);

        TimecardResult result = timecardService.calculate(clockIn, clockOut, 60);

        assertEquals(LocalDateTime.of(2026, 12, 30, 9, 0), result.getEffectiveStart());
        assertEquals(LocalDateTime.of(2026, 12, 30, 18, 15), result.getEffectiveEnd());
        assertEquals(495, result.getActualWorkMinutes());
        assertEquals(15, result.getOvertimeMinutes());
    }

    @Test
    @DisplayName("休憩時間が勤務時間を超える場合、実働時間はマイナスにならず0分になること")
    void testBreakExceedsWorkTimeReturnsZero() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 9, 0);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 9, 30);

        TimecardResult result = timecardService.calculate(clockIn, clockOut, 60);

        assertEquals(0, result.getActualWorkMinutes());
        assertEquals(0, result.getOvertimeMinutes());
    }

    @Test
    @DisplayName("退勤日時が出勤日時より前の場合、IllegalArgumentExceptionがスローされること")
    void testClockOutBeforeClockInThrowsException() {
        LocalDateTime clockIn = LocalDateTime.of(2026, 12, 30, 18, 0);
        LocalDateTime clockOut = LocalDateTime.of(2026, 12, 30, 9, 0);

        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> timecardService.calculate(clockIn, clockOut, 60)
        );
        assertEquals("退勤日時は出勤日時より後にしてください", exception.getMessage());
    }
}
