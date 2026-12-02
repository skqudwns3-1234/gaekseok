package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.boxoffice.service.EndingRule.Level;

/** 보고 싶은 영화 목록 한 줄 (05_watch-wish) + 종료 임박 판단 재료와 결과 (07). 누적 관객은 10위 안에 있던 마지막 날까지의 값이다 */
public class WishRow {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private String movieCd;
    private String movieNm;
    private LocalDate openDt;  // 없으면 null
    private int audiAcc;
    private Integer nowRank;  // 저장된 가장 최근 날의 순위. 10위 밖이면 null
    private LocalDate lastTopDay;

    // 07 종료 임박 — 재료는 WishDao가, 결과는 EndingRule이 채운다
    private Integer nowScreens;  // 기준일 스크린. 10위 밖이면 null
    private Integer prevScreens;  // 7일 전(같은 요일) 스크린. 그날 10위 밖이거나 수집 안 했으면 null
    private Integer lastRank;  // 마지막으로 10위 안이던 날의 순위
    private int outDays;  // 마지막 10위 뒤 저장된 날 수 (수집이 빈 날은 세지 않음)
    private double drop;  // 스크린이 준 비율 (종료 임박일 때만)
    private Level level = Level.NONE;
    private LocalDate basis;  // 기준일 — 가장 최근에 수집한 날
    private String reason;  // 이유 한 줄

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

    public Integer getNowScreens() {
        return nowScreens;
    }

    public void setNowScreens(Integer nowScreens) {
        this.nowScreens = nowScreens;
    }

    public Integer getPrevScreens() {
        return prevScreens;
    }

    public void setPrevScreens(Integer prevScreens) {
        this.prevScreens = prevScreens;
    }

    public Integer getLastRank() {
        return lastRank;
    }

    public void setLastRank(Integer lastRank) {
        this.lastRank = lastRank;
    }

    public int getOutDays() {
        return outDays;
    }

    public void setOutDays(int outDays) {
        this.outDays = outDays;
    }

    public double getDrop() {
        return drop;
    }

    public void setDrop(double drop) {
        this.drop = drop;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDate getBasis() {
        return basis;
    }

    public void setBasis(LocalDate basis) {
        this.basis = basis;
    }
}
