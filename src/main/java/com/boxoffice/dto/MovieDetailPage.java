package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** 영화 상세 화면 하나 (03_movies, FR-07). MovieService가 채운다 */
public class MovieDetailPage {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private Movie movie;
    private LocalDate latestStored;  // 저장된 가장 최근 날
    private List<TrendRow> trend = new ArrayList<>();
    private List<Milestone> milestones = new ArrayList<>();  // 관객 돌파 (06_compare)

    private int audiAcc;
    private int bestRank;
    private int days;
    private int maxScreens;
    private Integer nowRank;  // 저장된 가장 최근 날의 순위. 10위 밖이면 null
    private LocalDate lastTopDay;  // 마지막으로 10위 안에 든 날
    private String heroDayText;  // 개봉 12일차 · 재개봉 4일차. 지금 10위 안일 때만
    private boolean reissue;

    /** 지금 10위 안이면 "지금 5위", 아니면 "마지막 10위 안 2026.09.22" (F11) */
    public String getStateText() {
        return nowRank != null ? "지금 " + nowRank + "위" : "마지막 10위 안 " + DAY.format(lastTopDay);
    }

    /** 제목 아래 정보. 없는 값은 빠진다 (M12) */
    public List<String> getInfos() {
        List<String> infos = new ArrayList<>();
        if (!movie.getDirectors().isEmpty()) {
            infos.add(String.join(", ", movie.getDirectors()) + " 감독");
        }
        if (!movie.getNations().isEmpty()) {
            infos.add(String.join(", ", movie.getNations()));
        }
        if (movie.getWatchGradeNm() != null) {
            infos.add(movie.getWatchGradeNm());
        }
        if (movie.getShowTm() != null && movie.getShowTm() > 0) {
            infos.add(movie.getShowTm() + "분");
        }
        infos.add(movie.getOpenDt() == null ? "개봉일 미상" : DAY.format(movie.getOpenDt()) + " 개봉");
        return infos;
    }

    public String getGenreText() {
        return String.join(", ", movie.getGenres());
    }

    public String getBasisText() {
        return DAY.format(latestStored) + " 기준 · 10위 안에 있던 날의 기록" + (reissue ? " · 누적은 첫 개봉 때 포함" : "");
    }

    /** 저장되지 않은 날이 낀 구간이 있는가 — 차트의 빈 곳을 "10위 밖"이라고만 할 수 없다 (T2) */
    public boolean isAnyUnknown() {
        for (TrendRow row : trend) {
            if (row.isGap() && row.isUnknown()) {
                return true;
            }
        }
        return false;
    }

    public String getAudiAccText() {
        return String.format("%,d", audiAcc);
    }

    public String getMaxScreensText() {
        return String.format("%,d", maxScreens);
    }

    public Movie getMovie() {
        return movie;
    }

    public void setMovie(Movie movie) {
        this.movie = movie;
    }

    public void setLatestStored(LocalDate latestStored) {
        this.latestStored = latestStored;
    }

    public List<TrendRow> getTrend() {
        return trend;
    }

    public void setTrend(List<TrendRow> trend) {
        this.trend = trend;
    }

    public List<Milestone> getMilestones() {
        return milestones;
    }

    public void setMilestones(List<Milestone> milestones) {
        this.milestones = milestones;
    }

    public int getAudiAcc() {
        return audiAcc;
    }

    public void setAudiAcc(int audiAcc) {
        this.audiAcc = audiAcc;
    }

    public int getBestRank() {
        return bestRank;
    }

    public void setBestRank(int bestRank) {
        this.bestRank = bestRank;
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        this.days = days;
    }

    public int getMaxScreens() {
        return maxScreens;
    }

    public void setMaxScreens(int maxScreens) {
        this.maxScreens = maxScreens;
    }

    public Integer getNowRank() {
        return nowRank;
    }

    public void setNowRank(Integer nowRank) {
        this.nowRank = nowRank;
    }

    public void setLastTopDay(LocalDate lastTopDay) {
        this.lastTopDay = lastTopDay;
    }

    public String getHeroDayText() {
        return heroDayText;
    }

    public void setHeroDayText(String heroDayText) {
        this.heroDayText = heroDayText;
    }

    public boolean isReissue() {
        return reissue;
    }

    public void setReissue(boolean reissue) {
        this.reissue = reissue;
    }
}
