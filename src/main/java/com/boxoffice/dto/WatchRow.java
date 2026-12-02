package com.boxoffice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** 관람 기록 목록 한 줄 (05_watch-wish) */
public class WatchRow {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private int recordId;
    private String movieCd;
    private String movieNm;
    private LocalDate openDt;  // 없으면 null
    private LocalDate watchedOn;
    private BigDecimal rating;
    private String review;  // 없으면 null
    private Integer rank;  // 관람한 날의 순위. 10위 밖이거나 자료가 없으면 null
    private boolean stored;  // 관람한 날의 박스오피스를 받아 두었는가
    private String releaseText;  // 개봉 12일차 · 개봉 전 상영. 알 수 없으면 null

    public String getYearText() {
        return openDt == null ? "미상" : String.valueOf(openDt.getYear());
    }

    public String getWatchedText() {
        return DAY.format(watchedOn);
    }

    /** FR-18 — "개봉 54일차 · 그날 2위". 10위 밖과 자료 없음을 나눠 적는다 */
    public String getWhenText() {
        String rankText = rank != null ? "그날 " + rank + "위" : stored ? "그날 10위 밖" : "순위 자료 없음";
        return releaseText == null ? rankText : releaseText + " · " + rankText;
    }

    public int getRecordId() {
        return recordId;
    }

    public void setRecordId(int recordId) {
        this.recordId = recordId;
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

    public LocalDate getWatchedOn() {
        return watchedOn;
    }

    public void setWatchedOn(LocalDate watchedOn) {
        this.watchedOn = watchedOn;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    public String getReview() {
        return review;
    }

    public void setReview(String review) {
        this.review = review;
    }

    public Integer getRank() {
        return rank;
    }

    public void setRank(Integer rank) {
        this.rank = rank;
    }

    public boolean isStored() {
        return stored;
    }

    public void setStored(boolean stored) {
        this.stored = stored;
    }

    public String getReleaseText() {
        return releaseText;
    }

    public void setReleaseText(String releaseText) {
        this.releaseText = releaseText;
    }
}
