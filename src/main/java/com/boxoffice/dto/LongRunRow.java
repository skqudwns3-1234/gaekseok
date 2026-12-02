package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** 롱런 한 줄 (09_stats) — 고른 기간에 10위 안이던 날 수 */
public class LongRunRow {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private String movieCd;
    private String movieNm;
    private LocalDate openDt;  // 없으면 null
    private int days;
    private LocalDate firstDay;  // 고른 기간 안에서 처음·마지막 10위 날
    private LocalDate lastDay;
    private int audiAcc;  // 10위 안 마지막 날까지의 누적 관객
    private LocalDate firstTopDay;  // 저장된 자료 전체에서 처음 10위에 든 날 — 재개봉 판단 (BR-06)
    private boolean reissue;
    private boolean before;  // 저장을 시작한 날 이미 10위 안 — 그 앞의 일수를 모름 (V6)

    public String getYearText() {
        return openDt == null ? "미상" : String.valueOf(openDt.getYear());
    }

    public String getRangeText() {
        return DAY.format(firstDay) + " ~ " + DAY.format(lastDay);
    }

    public String getAudiAccText() {
        return String.format("%,d", audiAcc);
    }

    public String getMovieCd() {
        return movieCd;
    }

    public void setMovieCd(String movieCd) {
        this.movieCd = movieCd;
    }

    public String getMovieNm() {
        return movieNm;
    }

    public void setMovieNm(String movieNm) {
        this.movieNm = movieNm;
    }

    public LocalDate getOpenDt() {
        return openDt;
    }

    public void setOpenDt(LocalDate openDt) {
        this.openDt = openDt;
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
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

    public int getAudiAcc() {
        return audiAcc;
    }

    public void setAudiAcc(int audiAcc) {
        this.audiAcc = audiAcc;
    }

    public LocalDate getFirstTopDay() {
        return firstTopDay;
    }

    public void setFirstTopDay(LocalDate firstTopDay) {
        this.firstTopDay = firstTopDay;
    }

    public boolean isReissue() {
        return reissue;
    }

    public void setReissue(boolean reissue) {
        this.reissue = reissue;
    }

    public boolean isBefore() {
        return before;
    }

    public void setBefore(boolean before) {
        this.before = before;
    }
}
