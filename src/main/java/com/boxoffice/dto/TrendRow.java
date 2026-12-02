package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 영화 상세의 흥행 추이 한 줄 (03_movies).
 * 10위 안에 있던 하루이거나, 그 사이 10위 밖이던 기간(gap)이다 (EX-12).
 */
public class TrendRow {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private LocalDate day;
    private int rank;
    private int audiCnt;
    private int audiAcc;
    private int scrnCnt;
    private String dayText;  // 12일차 · 개봉 전 상영
    private long nth;  // 며칠째. 개봉 전이면 0 이하 (06_compare)

    private boolean gap;
    private LocalDate gapTo;
    private int gapDays;
    private boolean unknown;  // 기간 안에 저장되지 않은 날이 있음 — 10위 밖이었는지 알 수 없다

    /** 10위 밖이던 기간. from·to 모두 포함 */
    public static TrendRow gap(LocalDate from, LocalDate to, int days, boolean unknown) {
        TrendRow row = new TrendRow();
        row.gap = true;
        row.day = from;
        row.gapTo = to;
        row.gapDays = days;
        row.unknown = unknown;
        return row;
    }

    public String getGapText() {
        String period = gapDays == 1 ? DAY.format(day) : DAY.format(day) + " ~ " + DAY.format(gapTo);
        return period + " · " + gapDays + "일 " + (unknown ? "10위 밖이거나 저장되지 않음" : "10위 밖");
    }

    public String getIso() {
        return day.toString();
    }

    public String getDateText() {
        return DAY.format(day);
    }

    public String getAudiCntText() {
        return String.format("%,d", audiCnt);
    }

    public String getAudiAccText() {
        return String.format("%,d", audiAcc);
    }

    public String getScrnCntText() {
        return String.format("%,d", scrnCnt);
    }

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }

    public int getAudiCnt() {
        return audiCnt;
    }

    public void setAudiCnt(int audiCnt) {
        this.audiCnt = audiCnt;
    }

    public int getAudiAcc() {
        return audiAcc;
    }

    public void setAudiAcc(int audiAcc) {
        this.audiAcc = audiAcc;
    }

    public int getScrnCnt() {
        return scrnCnt;
    }

    public void setScrnCnt(int scrnCnt) {
        this.scrnCnt = scrnCnt;
    }

    public String getDayText() {
        return dayText;
    }

    public void setDayText(String dayText) {
        this.dayText = dayText;
    }

    public long getNth() {
        return nth;
    }

    public void setNth(long nth) {
        this.nth = nth;
    }

    public boolean isGap() {
        return gap;
    }

    public int getGapDays() {
        return gapDays;
    }

    public boolean isUnknown() {
        return unknown;
    }
}
