package com.boxoffice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** 내 취향 리포트 화면 하나 (08_report, FR-15). ReportRule이 채운다 */
public class ReportPage {

    /** 서로 다른 영화가 이만큼 있어야 만든다 (BR-10, RQ15) */
    public static final int MIN_MOVIES = 5;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private int movieCount;  // 서로 다른 영화 (N차 관람은 1편)
    private int recordCount;
    private LocalDate firstDay;  // 내 첫 관람일
    private LocalDate lastDay;
    private BigDecimal average;  // 영화마다 마지막 평점의 평균, 소수 한 자리
    private Share topGenre;
    private int match;  // 대중과 겹치는 정도 0~100 (BR-11)
    private List<Share> genres = new ArrayList<>();  // "그 밖"이 있으면 맨 끝
    private int restGenres;  // "그 밖"으로 합친 장르 수
    private List<Share> nations = new ArrayList<>();
    private List<Share> directors = new ArrayList<>();  // 2편 이상만
    private int oneDirectors;  // 1편씩인 감독 수
    private int noDirector;  // 감독 정보 없는 영화 수
    private LocalDate publicFrom;  // 대중을 본 기간
    private LocalDate publicTo;
    private boolean wholePeriod;  // 관람한 기간에 수집한 자료가 없어 수집 전체와 비교했나

    public boolean isEnough() {
        return movieCount >= MIN_MOVIES;
    }

    /** 70% 이상 · 40~69% · 40% 미만 (R5) */
    public String getMatchText() {
        if (match >= 70) {
            return "대중과 많이 겹쳐요";
        }
        return match >= 40 ? "대중과 꽤 비슷해요" : "대중과 다른 편이에요";
    }

    public String getRangeText() {
        return firstDay == null ? "" : DAY.format(firstDay) + " ~ " + DAY.format(lastDay);
    }

    public String getPublicText() {
        if (publicFrom == null) {
            return "비교할 박스오피스 자료가 없어요";
        }
        String range = DAY.format(publicFrom) + " ~ " + DAY.format(publicTo);
        return wholePeriod ? "관람한 기간에 수집한 박스오피스가 없어 수집한 전체 기간(" + range + ")의 10위 안 관객과 비교했어요"
                : "대중은 " + range + " 박스오피스 10위 안 관객이에요";
    }

    public int getMovieCount() {
        return movieCount;
    }

    public void setMovieCount(int movieCount) {
        this.movieCount = movieCount;
    }

    public int getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(int recordCount) {
        this.recordCount = recordCount;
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

    public BigDecimal getAverage() {
        return average;
    }

    public void setAverage(BigDecimal average) {
        this.average = average;
    }

    public Share getTopGenre() {
        return topGenre;
    }

    public void setTopGenre(Share topGenre) {
        this.topGenre = topGenre;
    }

    public int getMatch() {
        return match;
    }

    public void setMatch(int match) {
        this.match = match;
    }

    public List<Share> getGenres() {
        return genres;
    }

    public void setGenres(List<Share> genres) {
        this.genres = genres;
    }

    public int getRestGenres() {
        return restGenres;
    }

    public void setRestGenres(int restGenres) {
        this.restGenres = restGenres;
    }

    public List<Share> getNations() {
        return nations;
    }

    public void setNations(List<Share> nations) {
        this.nations = nations;
    }

    public List<Share> getDirectors() {
        return directors;
    }

    public void setDirectors(List<Share> directors) {
        this.directors = directors;
    }

    public int getOneDirectors() {
        return oneDirectors;
    }

    public void setOneDirectors(int oneDirectors) {
        this.oneDirectors = oneDirectors;
    }

    public int getNoDirector() {
        return noDirector;
    }

    public void setNoDirector(int noDirector) {
        this.noDirector = noDirector;
    }

    public LocalDate getPublicFrom() {
        return publicFrom;
    }

    public void setPublicFrom(LocalDate publicFrom) {
        this.publicFrom = publicFrom;
    }

    public LocalDate getPublicTo() {
        return publicTo;
    }

    public void setPublicTo(LocalDate publicTo) {
        this.publicTo = publicTo;
    }

    public boolean isWholePeriod() {
        return wholePeriod;
    }

    public void setWholePeriod(boolean wholePeriod) {
        this.wholePeriod = wholePeriod;
    }
}
