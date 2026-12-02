package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 순위표 한 줄 (02_boxoffice). DAO가 채운 값과 서비스가 계산한 값(tied·comeback·dayText…)을 함께 담는다.
 * 화면 글자는 getter에서 만든다 — JSTL fmt는 LocalDate를 못 받고, 숫자 쉼표 모양이 브라우저 언어를 따라 바뀐다 (NFR-10).
 */
public class BoxOfficeRow {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    // ---- DAO가 채움 ----
    private int rank;
    private int rankInten;
    private String rankOldAndNew;
    private int audiCnt;
    private Integer audiInten;  // 없으면 null
    private int audiAcc;
    private int scrnCnt;
    private String movieCd;
    private String movieNm;
    private LocalDate openDt;  // 없으면 null
    private LocalDate firstTopDt;  // 저장된 자료에서 처음 10위에 든 날 (BR-06)

    // ---- 서비스가 계산 ----
    private boolean tied;  // 공동 순위 (BR-01)
    private boolean reissue;  // 재개봉 (BR-06)
    private boolean comeback;  // 역주행 (E5)
    private String dayText;  // 12일차 · 개봉 전 상영 · 10위 안 5일차
    private String heroDayText;  // 개봉 12일차 · 재개봉 3일차

    /** KOBIS의 NEW는 "처음 나옴"이 아니라 "전날 순위에 없던 영화" (api-spec A1, P114 실측) */
    public boolean isNewEntry() {
        return "NEW".equals(rankOldAndNew);
    }

    /** CSS 클래스 이름: new · up · down · same */
    public String getChangeKind() {
        if (isNewEntry()) {
            return "new";
        }
        return rankInten > 0 ? "up" : rankInten < 0 ? "down" : "same";
    }

    public String getChangeText() {
        switch (getChangeKind()) {
            case "new":
                return "NEW";
            case "up":
                return "▲" + rankInten;
            case "down":
                return "▼" + -rankInten;
            default:
                return "–";
        }
    }

    /** 기호를 읽지 못하는 화면 읽기 프로그램용 */
    public String getChangeLabel() {
        switch (getChangeKind()) {
            case "new":
                return "전날 순위에 없던 영화";
            case "up":
                return rankInten + "계단 오름";
            case "down":
                return -rankInten + "계단 내림";
            default:
                return "변동 없음";
        }
    }

    public String getOpenText() {
        return openDt == null ? "개봉일 미상" : DAY.format(openDt) + " 개봉";
    }

    public String getAudiCntText() {
        return String.format("%,d", audiCnt);
    }

    public String getAudiAccText() {
        return String.format("%,d", audiAcc);
    }

    public String getScrnCntText() {
        return String.format("%,d", scrnCnt);
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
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

    public LocalDate getFirstTopDt() {
        return firstTopDt;
    }

    public void setFirstTopDt(LocalDate firstTopDt) {
        this.firstTopDt = firstTopDt;
    }

    public boolean isTied() {
        return tied;
    }

    public void setTied(boolean tied) {
        this.tied = tied;
    }

    public boolean isReissue() {
        return reissue;
    }

    public void setReissue(boolean reissue) {
        this.reissue = reissue;
    }

    public boolean isComeback() {
        return comeback;
    }

    public void setComeback(boolean comeback) {
        this.comeback = comeback;
    }

    public String getDayText() {
        return dayText;
    }

    public void setDayText(String dayText) {
        this.dayText = dayText;
    }

    public String getHeroDayText() {
        return heroDayText;
    }

    public void setHeroDayText(String heroDayText) {
        this.heroDayText = heroDayText;
    }
}
