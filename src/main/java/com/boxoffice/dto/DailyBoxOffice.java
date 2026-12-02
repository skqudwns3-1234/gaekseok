package com.boxoffice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 일별 박스오피스 한 줄 (daily_box_offices). 01_collect.
 * 제목·개봉일은 이 표에 저장하지 않고, 처음 보는 영화의 기본 줄(movies)을 넣을 때만 쓴다.
 */
public class DailyBoxOffice {

    private LocalDate targetDt;
    private int rank;  // 1~10, DB 칸은 rank_no
    private String movieCd;
    private String movieNm;
    private LocalDate openDt;  // 없으면 null
    private int rankInten;
    private String rankOldAndNew;  // NEW / OLD (받은 대문자 그대로)
    private int audiCnt;
    private Integer audiInten;
    private BigDecimal audiChange;  // 실측 최대 101,420.7
    private int audiAcc;
    private int scrnCnt;
    private int showCnt;
    private Long salesAmt;  // int를 넘음 (K5)
    private BigDecimal salesShare;
    private Long salesAcc;

    public LocalDate getTargetDt() {
        return targetDt;
    }

    public void setTargetDt(LocalDate targetDt) {
        this.targetDt = targetDt;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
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

    public int getRankInten() {
        return rankInten;
    }

    public void setRankInten(int rankInten) {
        this.rankInten = rankInten;
    }

    public String getRankOldAndNew() {
        return rankOldAndNew;
    }

    public void setRankOldAndNew(String rankOldAndNew) {
        this.rankOldAndNew = rankOldAndNew;
    }

    public int getAudiCnt() {
        return audiCnt;
    }

    public void setAudiCnt(int audiCnt) {
        this.audiCnt = audiCnt;
    }

    public Integer getAudiInten() {
        return audiInten;
    }

    public void setAudiInten(Integer audiInten) {
        this.audiInten = audiInten;
    }

    public BigDecimal getAudiChange() {
        return audiChange;
    }

    public void setAudiChange(BigDecimal audiChange) {
        this.audiChange = audiChange;
    }

    public int getAudiAcc() {
        return audiAcc;
    }

    public void setAudiAcc(int audiAcc) {
        this.audiAcc = audiAcc;
    }

    public int getScrnCnt() {
        return scrnCnt;
    }

    public void setScrnCnt(int scrnCnt) {
        this.scrnCnt = scrnCnt;
    }

    public int getShowCnt() {
        return showCnt;
    }

    public void setShowCnt(int showCnt) {
        this.showCnt = showCnt;
    }

    public Long getSalesAmt() {
        return salesAmt;
    }

    public void setSalesAmt(Long salesAmt) {
        this.salesAmt = salesAmt;
    }

    public BigDecimal getSalesShare() {
        return salesShare;
    }

    public void setSalesShare(BigDecimal salesShare) {
        this.salesShare = salesShare;
    }

    public Long getSalesAcc() {
        return salesAcc;
    }

    public void setSalesAcc(Long salesAcc) {
        this.salesAcc = salesAcc;
    }
}
