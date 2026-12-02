package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.YearMonth;

/** 통계의 한 달 (09_stats) — 그달 박스오피스 10위 안 관객 합 */
public class MonthRow {

    private YearMonth month;
    private int days;  // 저장된 날 수
    private long audience;
    private LocalDate firstDay;  // 그달 저장된 첫날
    private LocalDate lastDay;  // 그달 저장된 마지막 날
    private double width;  // 막대 폭(%) — 가장 많은 달이 100
    private boolean withYear;  // 자료가 두 해 이상이면 이름에 연도를 붙인다 (09 U1)

    /** 저장된 날이 하나도 없는 달 — 앞뒤 달 사이에 끼어 있어 줄로만 보인다 (09 U2) */
    public boolean isMissing() {
        return days == 0;
    }

    /** "8월", 두 해 이상이면 "2025.12" */
    public String getLabel() {
        return withYear ? String.format("%d.%02d", month.getYear(), month.getMonthValue()) : month.getMonthValue() + "월";
    }

    public String getValue() {
        return month.toString();
    }

    public String getAudienceText() {
        return String.format("%,d", audience);
    }

    /** 다 찬 달은 "31일", 덜 찬 달은 "12.01까지 · 1일치" (V3) */
    public String getDaysText() {
        if (isMissing()) {
            return "자료 없음";
        }
        if (days >= month.lengthOfMonth()) {
            return days + "일";
        }
        return String.format("%02d.%02d까지 · %d일치", lastDay.getMonthValue(), lastDay.getDayOfMonth(), days);
    }

    public String getWidthText() {
        return String.format("%.1f", Math.min(100, Math.max(0, width)));
    }

    public YearMonth getMonth() {
        return month;
    }

    public void setMonth(YearMonth month) {
        this.month = month;
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
    }

    public long getAudience() {
        return audience;
    }

    public void setAudience(long audience) {
        this.audience = audience;
    }

    public LocalDate getFirstDay() {
        return firstDay;
    }

    public void setFirstDay(LocalDate firstDay) {
        this.firstDay = firstDay;
    }

    public LocalDate getLastDay() {
        return lastDay;
    }

    public void setLastDay(LocalDate lastDay) {
        this.lastDay = lastDay;
    }

    public double getWidth() {
        return width;
    }

    public void setWidth(double width) {
        this.width = width;
    }

    public boolean isWithYear() {
        return withYear;
    }

    public void setWithYear(boolean withYear) {
        this.withYear = withYear;
    }
}
