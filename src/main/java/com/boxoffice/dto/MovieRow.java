package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** 영화 찾기 목록 한 줄 (03_movies). 누적 관객은 10위 안에 있던 마지막 날까지의 값이다 */
public class MovieRow {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private String movieCd;
    private String movieNm;
    private LocalDate openDt;  // 없으면 null
    private String genres;  // "액션, 드라마". 없으면 null
    private String nations;
    private int audiAcc;
    private int bestRank;
    private int days;  // 10위 안에 든 날 수

    /** 같은 제목의 다른 영화를 가르는 개봉연도 (BR-18) */
    public String getYearText() {
        return openDt == null ? "미상" : String.valueOf(openDt.getYear());
    }

    public String getOpenText() {
        return openDt == null ? "개봉일 미상" : DAY.format(openDt);
    }

    public String getGenreText() {
        return genres == null ? "장르 미상" : genres;
    }

    public String getNationText() {
        return nations == null ? "국가 미상" : nations;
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

    public void setOpenDt(LocalDate openDt) {
        this.openDt = openDt;
    }

    public void setGenres(String genres) {
        this.genres = genres;
    }

    public void setNations(String nations) {
        this.nations = nations;
    }

    public void setAudiAcc(int audiAcc) {
        this.audiAcc = audiAcc;
    }

    public int getBestRank() {
        return bestRank;
    }

    public void setBestRank(int bestRank) {
        this.bestRank = bestRank;
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
    }
}
