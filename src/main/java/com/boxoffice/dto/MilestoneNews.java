package com.boxoffice.dto;

// 홈의 "최근 관객 돌파" 한 줄 (FR-09)
public class MilestoneNews {

    private final String movieCd;
    private final String movieNm;
    private final Milestone milestone;
    private final boolean reissue;

    public MilestoneNews(String movieCd, String movieNm, Milestone milestone, boolean reissue) {
        this.movieCd = movieCd;
        this.movieNm = movieNm;
        this.milestone = milestone;
        this.reissue = reissue;
    }

    public String getMovieCd() {
        return movieCd;
    }

    public String getMovieNm() {
        return movieNm;
    }

    // 일차 글자 : 예) 53일차 · 재개봉 3일차
    public String getDayText() {
        return (reissue ? "재개봉 " : "") + milestone.getDayText();
    }

    public Milestone getMilestone() {
        return milestone;
    }
}
