package com.boxoffice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** 영화 상세에 보일 내 상태 (05_watch-wish, Y10) */
public class MyMovie {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private boolean wished;
    private int count;  // 내 관람 기록 수
    private LocalDate lastDay;  // 기록이 없으면 null
    private BigDecimal lastRating;

    public String getLastText() {
        return lastDay == null ? "" : "마지막 " + DAY.format(lastDay) + " · 평점 " + lastRating;
    }

    public boolean isWished() {
        return wished;
    }

    public void setWished(boolean wished) {
        this.wished = wished;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public LocalDate getLastDay() {
        return lastDay;
    }

    public void setLastDay(LocalDate lastDay) {
        this.lastDay = lastDay;
    }

    public BigDecimal getLastRating() {
        return lastRating;
    }

    public void setLastRating(BigDecimal lastRating) {
        this.lastRating = lastRating;
    }
}
