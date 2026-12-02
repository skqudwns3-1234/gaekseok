package com.boxoffice.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.boxoffice.dto.LongRunRow;
import com.boxoffice.dto.MonthRow;
import com.boxoffice.dto.Share;
import com.boxoffice.dto.StatsPage;

/** 통계 계산 (09_stats, FR-16). DB를 쓰지 않는 계산만 한다 */
public final class StatsRule {

    /** 롱런 줄 수 */
    public static final int LONG_RUNS = 10;

    private StatsRule() {
    }

    /**
     * 주소의 month를 다듬는다 — "2026-08"처럼 네 자리-두 자리이고 저장된 달일 때만 (V1, G2).
     * @return 쓸 달. 비었으면 null(전체). 쓸 수 없으면 null이고 notice에 까닭을 남긴다
     */
    static YearMonth pickMonth(String value, List<MonthRow> months, StatsPage page) {
        if (value == null || value.isBlank()) {
            return null;
        }
        YearMonth month = null;
        try {
            month = value.strip().matches("[0-9]{4}-[0-9]{2}") ? YearMonth.parse(value.strip()) : null;
        } catch (DateTimeParseException e) {
            month = null;  // 2026-13
        }
        for (MonthRow row : months) {
            if (row.getMonth().equals(month) && !row.isMissing()) {
                return month;
            }
        }
        page.setNotice("그 달은 저장된 자료가 없어 전체 기간을 보여 드려요.");
        return null;
    }

    /** 고른 기간 — 달이면 그달 중 저장된 날, 아니면 저장된 전체 */
    static LocalDate[] period(YearMonth month, LocalDate storedFirst, LocalDate storedLast) {
        if (month == null) {
            return new LocalDate[] {storedFirst, storedLast};
        }
        LocalDate from = month.atDay(1).isBefore(storedFirst) ? storedFirst : month.atDay(1);
        LocalDate to = month.atEndOfMonth().isAfter(storedLast) ? storedLast : month.atEndOfMonth();
        return new LocalDate[] {from, to};
    }

    /**
     * 첫 달부터 마지막 달까지 빈 달을 "자료 없음" 줄로 채우고(U2), 두 해 이상이면 이름에 연도를 붙인다(U1).
     * @param months 저장된 달, 이른 달부터
     */
    static List<MonthRow> fill(List<MonthRow> months) {
        List<MonthRow> all = new ArrayList<>();
        if (months.isEmpty()) {
            return all;
        }
        boolean withYear = months.get(0).getMonth().getYear() != months.get(months.size() - 1).getMonth().getYear();
        int i = 0;
        for (YearMonth m = months.get(0).getMonth(); !m.isAfter(months.get(months.size() - 1).getMonth()); m = m.plusMonths(1)) {
            MonthRow row;
            if (months.get(i).getMonth().equals(m)) {
                row = months.get(i++);
            } else {
                row = new MonthRow();
                row.setMonth(m);
            }
            row.setWithYear(withYear);
            all.add(row);
        }
        return all;
    }

    /** 월별 막대 폭 — 가장 많은 달이 100 */
    static void widths(List<MonthRow> months) {
        long max = 0;
        for (MonthRow row : months) {
            max = Math.max(max, row.getAudience());
        }
        for (MonthRow row : months) {
            row.setWidth(max > 0 ? row.getAudience() * 100.0 / max : 0);
        }
    }

    /** 장르 점유율 — 많은 순, 3% 미만은 "그 밖" (V5, 08과 같은 계산) */
    static List<Share> genres(Map<String, Double> audience) {
        List<Share> rows = new ArrayList<>();
        for (Map.Entry<String, Double> e : GenreShare.fractions(audience).entrySet()) {
            rows.add(new Share(e.getKey(), 0, e.getValue() * 100, e.getValue() * 100));
        }
        rows.sort(Comparator.comparingDouble(Share::getPublicPercent).reversed().thenComparing(Share::getName));
        return GenreShare.foldRest(rows, row -> row.getPublicPercent() >= GenreShare.SHOW_PERCENT);
    }

    /** 롱런 줄에 재개봉(BR-06)·"1.1 전부터"(V6)를 붙인다 */
    static void marks(List<LongRunRow> rows, LocalDate storedFirst) {
        for (LongRunRow row : rows) {
            row.setReissue(row.getFirstTopDay() != null && ReleaseDay.isReissue(row.getOpenDt(), row.getFirstTopDay()));
            row.setBefore(row.getFirstDay().equals(storedFirst));
        }
    }
}
