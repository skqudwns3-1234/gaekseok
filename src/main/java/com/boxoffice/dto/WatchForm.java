package com.boxoffice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 관람 기록 입력값과 칸별 안내 (05_watch-wish). 적은 글자를 그대로 담아 두었다가 오류 때 다시 보여 준다 (EX-18) */
public class WatchForm {

    private String day = "";
    private String rating = "";
    private String review = "";
    private String dayError;
    private String ratingError;
    private String reviewError;

    // 검사를 통과한 값 — 저장할 때는 이것만 쓴다
    private LocalDate dayValue;
    private BigDecimal ratingValue;
    private String reviewValue;  // 없으면 null

    public boolean isValid() {
        return dayError == null && ratingError == null && reviewError == null;
    }

    public String getDay() {
        return day;
    }

    public void setDay(String day) {
        this.day = day;
    }

    public String getRating() {
        return rating;
    }

    public void setRating(String rating) {
        this.rating = rating;
    }

    public String getReview() {
        return review;
    }

    public void setReview(String review) {
        this.review = review;
    }

    public String getDayError() {
        return dayError;
    }

    public void setDayError(String dayError) {
        this.dayError = dayError;
    }

    public String getRatingError() {
        return ratingError;
    }

    public void setRatingError(String ratingError) {
        this.ratingError = ratingError;
    }

    public String getReviewError() {
        return reviewError;
    }

    public void setReviewError(String reviewError) {
        this.reviewError = reviewError;
    }

    public LocalDate getDayValue() {
        return dayValue;
    }

    public void setDayValue(LocalDate dayValue) {
        this.dayValue = dayValue;
    }

    public BigDecimal getRatingValue() {
        return ratingValue;
    }

    public void setRatingValue(BigDecimal ratingValue) {
        this.ratingValue = ratingValue;
    }

    public String getReviewValue() {
        return reviewValue;
    }

    public void setReviewValue(String reviewValue) {
        this.reviewValue = reviewValue;
    }
}
