package com.boxoffice.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 영화 한 편 (movies + 장르·국가·감독). 01_collect.
 * 상세를 받기 전에는 코드·제목·개봉일만 있다 (detailLoaded=false).
 */
public class Movie {

    private String movieCd;  // KOBIS 영화 코드, 숫자 8자리
    private String movieNm;
    private String movieNmEn;
    private LocalDate openDt;  // 없으면 null
    private Integer prdtYear;  // 없으면 null
    private Integer showTm;  // 상영 시간(분), 없으면 null
    private String typeNm;
    private String prdtStatNm;
    private String watchGradeNm;  // 심의 목록의 마지막 것 (D14)
    private List<String> genres = new ArrayList<>();  // KOBIS가 준 순서
    private List<String> nations = new ArrayList<>();
    private List<String> directors = new ArrayList<>();  // 0명일 수 있음
    private boolean detailLoaded;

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

    public String getMovieNmEn() {
        return movieNmEn;
    }

    public void setMovieNmEn(String movieNmEn) {
        this.movieNmEn = movieNmEn;
    }

    public LocalDate getOpenDt() {
        return openDt;
    }

    public void setOpenDt(LocalDate openDt) {
        this.openDt = openDt;
    }

    public Integer getPrdtYear() {
        return prdtYear;
    }

    public void setPrdtYear(Integer prdtYear) {
        this.prdtYear = prdtYear;
    }

    public Integer getShowTm() {
        return showTm;
    }

    public void setShowTm(Integer showTm) {
        this.showTm = showTm;
    }

    public String getTypeNm() {
        return typeNm;
    }

    public void setTypeNm(String typeNm) {
        this.typeNm = typeNm;
    }

    public String getPrdtStatNm() {
        return prdtStatNm;
    }

    public void setPrdtStatNm(String prdtStatNm) {
        this.prdtStatNm = prdtStatNm;
    }

    public String getWatchGradeNm() {
        return watchGradeNm;
    }

    public void setWatchGradeNm(String watchGradeNm) {
        this.watchGradeNm = watchGradeNm;
    }

    public List<String> getGenres() {
        return genres;
    }

    public void setGenres(List<String> genres) {
        this.genres = genres;
    }

    public List<String> getNations() {
        return nations;
    }

    public void setNations(List<String> nations) {
        this.nations = nations;
    }

    public List<String> getDirectors() {
        return directors;
    }

    public void setDirectors(List<String> directors) {
        this.directors = directors;
    }

    public boolean isDetailLoaded() {
        return detailLoaded;
    }

    public void setDetailLoaded(boolean detailLoaded) {
        this.detailLoaded = detailLoaded;
    }
}
