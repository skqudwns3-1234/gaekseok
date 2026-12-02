package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 지금 DB에 저장된 양 — 수집 화면 맨 위 숫자 4개. 01_collect.
 */
public class CollectStatus {

    private int days;  // 저장한 날
    private LocalDate firstDt;  // 없으면 null
    private LocalDate lastDt;
    private int movies;
    private int noDetailMovies;  // 상세를 아직 못 받은 영화

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    public String getFirstText() {
        return firstDt == null ? "" : DAY.format(firstDt);
    }

    public String getLastText() {
        return lastDt == null ? "" : DAY.format(lastDt);
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
    }

    public LocalDate getFirstDt() {
        return firstDt;
    }

    public void setFirstDt(LocalDate firstDt) {
        this.firstDt = firstDt;
    }

    public LocalDate getLastDt() {
        return lastDt;
    }

    public void setLastDt(LocalDate lastDt) {
        this.lastDt = lastDt;
    }

    public int getMovies() {
        return movies;
    }

    public void setMovies(int movies) {
        this.movies = movies;
    }

    public int getNoDetailMovies() {
        return noDetailMovies;
    }

    public void setNoDetailMovies(int noDetailMovies) {
        this.noDetailMovies = noDetailMovies;
    }
}
