package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 비교하려고 고른 영화 하나 (06_compare). CompareService가 채운다 */
public class CompareMovie {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MM.dd");

    private final Movie movie;
    private LocalDate startDay;  // 1일차인 날
    private LocalDate latest;  // 저장된 가장 최근 날
    private long nowNth;  // latest가 며칠째인가
    private int audiAcc;
    private boolean reissue;
    private final Map<Integer, TrendRow> byNth = new HashMap<>();  // N일차 → 그날
    private Set<LocalDate> stored = new HashSet<>();  // 저장된 날
    private List<Milestone> milestones = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();

    public CompareMovie(Movie movie) {
        this.movie = movie;
    }

    public String getCode() {
        return movie.getMovieCd();
    }

    public String getName() {
        return movie.getMovieNm();
    }

    public String getYearText() {
        return movie.getOpenDt() == null ? "미상" : String.valueOf(movie.getOpenDt().getYear());
    }

    public String getOpenText() {
        return movie.getOpenDt() == null ? "개봉일 미상" : DAY.format(movie.getOpenDt()) + " 개봉";
    }

    /** "오늘"이 아니라 저장된 마지막 날 기준이다 */
    public String getBasisText() {
        if (nowNth < 1) {
            return "개봉 전";
        }
        return MONTH_DAY.format(latest) + " 기준 " + (reissue ? "재개봉 " : movie.getOpenDt() == null ? "처음 10위에 든 뒤 " : "") + nowNth + "일차";
    }

    public String getAudiAccText() {
        return String.format("%,d", audiAcc);
    }

    /** 그 일차에 값이 없는 이유 (H7) — 안 온 날 / 저장했는데 10위에 없음 / 저장하지 않아 모름 */
    public String whyEmpty(int nth) {
        LocalDate day = startDay.plusDays(nth - 1);
        if (day.isAfter(latest)) {
            return "아직";
        }
        return stored.contains(day) ? "10위 밖" : "자료 없음";
    }

    public void setStored(Set<LocalDate> stored) {
        this.stored = stored;
    }

    public Movie getMovie() {
        return movie;
    }

    public LocalDate getStartDay() {
        return startDay;
    }

    public void setStartDay(LocalDate startDay) {
        this.startDay = startDay;
    }

    public void setLatest(LocalDate latest) {
        this.latest = latest;
    }

    public long getNowNth() {
        return nowNth;
    }

    public void setNowNth(long nowNth) {
        this.nowNth = nowNth;
    }

    public void setAudiAcc(int audiAcc) {
        this.audiAcc = audiAcc;
    }

    public boolean isReissue() {
        return reissue;
    }

    public void setReissue(boolean reissue) {
        this.reissue = reissue;
    }

    public Map<Integer, TrendRow> getByNth() {
        return byNth;
    }

    public List<Milestone> getMilestones() {
        return milestones;
    }

    public void setMilestones(List<Milestone> milestones) {
        this.milestones = milestones;
    }

    public List<String> getNotes() {
        return notes;
    }
}
