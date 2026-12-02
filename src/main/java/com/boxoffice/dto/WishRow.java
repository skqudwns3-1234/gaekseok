package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** 보고 싶은 영화 목록 한 줄 (05_watch-wish). 누적 관객은 10위 안에 있던 마지막 날까지의 값이다 */
public class WishRow {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private String movieCd;
    private String movieNm;
    private LocalDate openDt;  // 없으면 null
    private int audiAcc;
    private Integer nowRank;  // 저장된 가장 최근 날의 순위. 10위 밖이면 null
    private LocalDate lastTopDay;

    public String getYearText() {
        return openDt == null ? "미상" : String.valueOf(openDt.getYear());
    }

    public String getOpenText() {
        return openDt == null ? "개봉일 미상" : DAY.format(openDt);
    }

    public String getAudiAccText() {
        return String.format("%,d", audiAcc);
    }

    /** 영화 상세(MovieDetailPage.getStateText)와 같은 글자 */
    public String getStateText() {
        if (nowRank != null) {
            return "지금 " + nowRank + "위";
        }
        return lastTopDay == null ? "순위 자료 없음" : "마지막 10위 안 " + DAY.format(lastTopDay);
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

    public int getAudiAcc() {
        return audiAcc;
    }

    public void setAudiAcc(int audiAcc) {
        this.audiAcc = audiAcc;
    }

    public Integer getNowRank() {
        return nowRank;
    }

    public void setNowRank(Integer nowRank) {
        this.nowRank = nowRank;
    }

    public LocalDate getLastTopDay() {
        return lastTopDay;
    }

    public void setLastTopDay(LocalDate lastTopDay) {
        this.lastTopDay = lastTopDay;
    }
}
