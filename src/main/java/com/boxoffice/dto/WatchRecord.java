package com.boxoffice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** watch_records 한 줄 (05_watch-wish). 영화 제목·개봉일은 수정·삭제 화면에 쓰려고 같이 읽는다 */
public class WatchRecord {

    private int recordId;
    private int memberId;
    private String movieCd;
    private LocalDate watchedOn;
    private BigDecimal rating;  // 1.0~5.0. double이면 3.3이 정확히 담기지 않아 BigDecimal
    private String review;  // 없으면 null

    private String movieNm;
    private LocalDate openDt;  // 없으면 null

    public int getRecordId() {
        return recordId;
    }

    public void setRecordId(int recordId) {
        this.recordId = recordId;
    }

    public int getMemberId() {
        return memberId;
    }

    public void setMemberId(int memberId) {
        this.memberId = memberId;
    }

    public String getMovieCd() {
        return movieCd;
    }

    public void setMovieCd(String movieCd) {
        this.movieCd = movieCd;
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
}
