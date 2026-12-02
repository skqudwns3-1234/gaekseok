package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 홈·날짜별 박스오피스 화면 하나에 필요한 것 (02_boxoffice). BoxOfficeService가 채운다.
 * rows가 비어 있으면 emptyTitle·emptyText를 보여 준다.
 */
public class BoxOfficePage {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final DateTimeFormatter DAY_OF_WEEK = DateTimeFormatter.ofPattern("yyyy.MM.dd (E)", Locale.KOREAN);
    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MM.dd");

    private LocalDate day;  // 보여 주는 날짜. 저장된 자료가 하나도 없으면 null
    private LocalDate firstDay;  // 볼 수 있는 가장 이른 날 (E2)
    private LocalDate lastDay;  // 볼 수 있는 마지막 날
    private LocalDate latestStored;  // 저장된 가장 최근 날
    private String notice;  // 고른 날짜와 다른 날짜를 보여 줄 때의 안내. 없으면 null
    private String emptyTitle;
    private String emptyText;

    private List<BoxOfficeRow> rows = new ArrayList<>();
    private List<String> topDirectors = new ArrayList<>();
    private List<String> topGenres = new ArrayList<>();
    private List<BoxOfficeRow> entered = new ArrayList<>();  // 전날 10위 밖 → 오늘 10위 안
    private List<BoxOfficeRow> left = new ArrayList<>();  // 전날 10위 안 → 오늘 10위 밖
    private List<MilestoneNews> news = new ArrayList<>();  // 최근 관객 돌파, 홈에서만 (06_compare)
    private boolean comparable;  // 전날 자료가 있어 비교할 수 있는가

    // ---------- 화면 글자 ----------

    public String getDateText() {
        return day == null ? "" : DAY_OF_WEEK.format(day);
    }

    public String getDateIso() {
        return day == null ? "" : day.toString();
    }

    public String getFirstIso() {
        return firstDay == null ? "" : firstDay.toString();
    }

    public String getLastIso() {
        return lastDay == null ? "" : lastDay.toString();
    }

    public String getLatestIso() {
        return latestStored == null ? "" : latestStored.toString();
    }

    public String getLatestText() {
        return latestStored == null ? "" : DAY.format(latestStored);
    }

    /** 이전 날. 더 갈 수 없으면 null */
    public String getPrevIso() {
        LocalDate prev = previousDay();
        return prev == null ? null : prev.toString();
    }

    public String getPrevText() {
        LocalDate prev = previousDay();
        return prev == null ? "" : MONTH_DAY.format(prev);
    }

    /** 다음 날. 더 갈 수 없으면 null */
    public String getNextIso() {
        LocalDate next = nextDay();
        return next == null ? null : next.toString();
    }

    public String getNextText() {
        LocalDate next = nextDay();
        return next == null ? "" : MONTH_DAY.format(next);
    }

    private LocalDate previousDay() {
        return day == null || !day.isAfter(firstDay) ? null : day.minusDays(1);
    }

    private LocalDate nextDay() {
        return day == null || !day.isBefore(lastDay) ? null : day.plusDays(1);
    }

    /** 1위. 없으면 null */
    public BoxOfficeRow getTop() {
        return rows.isEmpty() ? null : rows.get(0);
    }

    public String getTopDirectorText() {
        return String.join(", ", topDirectors);
    }

    public String getTopGenreText() {
        return String.join(", ", topGenres);
    }

    public boolean isAnyReissue() {
        return rows.stream().anyMatch(BoxOfficeRow::isReissue);
    }

    public boolean isAnyComeback() {
        return rows.stream().anyMatch(BoxOfficeRow::isComeback);
    }

    // ---------- 값 ----------

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    public void setFirstDay(LocalDate firstDay) {
        this.firstDay = firstDay;
    }

    public void setLastDay(LocalDate lastDay) {
        this.lastDay = lastDay;
    }

    public void setLatestStored(LocalDate latestStored) {
        this.latestStored = latestStored;
    }

    public String getNotice() {
        return notice;
    }

    public void setNotice(String notice) {
        this.notice = notice;
    }

    public String getEmptyTitle() {
        return emptyTitle;
    }

    public void setEmptyTitle(String emptyTitle) {
        this.emptyTitle = emptyTitle;
    }

    public String getEmptyText() {
        return emptyText;
    }

    public void setEmptyText(String emptyText) {
        this.emptyText = emptyText;
    }

    public List<BoxOfficeRow> getRows() {
        return rows;
    }

    public void setRows(List<BoxOfficeRow> rows) {
        this.rows = rows;
    }

    public void setTopDirectors(List<String> topDirectors) {
        this.topDirectors = topDirectors;
    }

    public void setTopGenres(List<String> topGenres) {
        this.topGenres = topGenres;
    }

    public List<BoxOfficeRow> getEntered() {
        return entered;
    }

    public List<BoxOfficeRow> getLeft() {
        return left;
    }

    public List<MilestoneNews> getNews() {
        return news;
    }

    public void setNews(List<MilestoneNews> news) {
        this.news = news;
    }

    public boolean isComparable() {
        return comparable;
    }

    public void setComparable(boolean comparable) {
        this.comparable = comparable;
    }
}
