package com.boxoffice.dto;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** 통계 화면 하나 (09_stats, FR-16). StatsRule이 채운다 */
public class StatsPage {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private YearMonth month;  // 고른 달. 전체면 null
    private LocalDate storedFirst;  // 저장된 첫날 — 자료가 없으면 null
    private LocalDate storedLast;
    private String notice;  // 고른 달을 못 쓴 까닭 — 없으면 null
    private List<MonthRow> months = new ArrayList<>();
    private List<Share> genres = new ArrayList<>();
    private List<LongRunRow> longRuns = new ArrayList<>();

    /** 이름을 isEmpty로 하면 JSP에서 stats.empty가 되는데, empty는 EL 예약어라 화면이 깨진다 (E10을 09에서 다시 겪음) */
    public boolean isNoData() {
        return storedFirst == null;
    }

    public String getMonthValue() {
        return month == null ? "" : month.toString();
    }

    /** 섹션 제목에 붙는 기간 — "전체 기간" · "2026년 8월" */
    public String getPeriodText() {
        return month == null ? "전체 기간" : month.getYear() + "년 " + month.getMonthValue() + "월";
    }

    public String getStoredText() {
        return storedFirst == null ? "" : DAY.format(storedFirst) + " ~ " + DAY.format(storedLast);
    }

    /** "1.1 전부터"의 1.1 — 저장을 시작한 날 */
    public String getFirstShort() {
        return storedFirst == null ? "" : storedFirst.getMonthValue() + "." + storedFirst.getDayOfMonth();
    }

    /** 재개봉작이 있으면 범례에 "첫 개봉 때 포함"을 적는다 (09 U3) */
    public boolean isAnyReissue() {
        for (LongRunRow row : longRuns) {
            if (row.isReissue()) {
                return true;
            }
        }
        return false;
    }

    public boolean isAnyBefore() {
        for (LongRunRow row : longRuns) {
            if (row.isBefore()) {
                return true;
            }
        }
        return false;
    }

    public YearMonth getMonth() {
        return month;
    }

    public void setMonth(YearMonth month) {
        this.month = month;
    }

    public LocalDate getStoredFirst() {
        return storedFirst;
    }

    public void setStoredFirst(LocalDate storedFirst) {
        this.storedFirst = storedFirst;
    }

    public LocalDate getStoredLast() {
        return storedLast;
    }

    public void setStoredLast(LocalDate storedLast) {
        this.storedLast = storedLast;
    }

    public String getNotice() {
        return notice;
    }

    public void setNotice(String notice) {
        this.notice = notice;
    }

    public List<MonthRow> getMonths() {
        return months;
    }

    public void setMonths(List<MonthRow> months) {
        this.months = months;
    }

    public List<Share> getGenres() {
        return genres;
    }

    public void setGenres(List<Share> genres) {
        this.genres = genres;
    }

    public List<LongRunRow> getLongRuns() {
        return longRuns;
    }

    public void setLongRuns(List<LongRunRow> longRuns) {
        this.longRuns = longRuns;
    }
}
