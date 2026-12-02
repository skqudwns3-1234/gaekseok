package com.boxoffice.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.boxoffice.dao.BoxOfficeDao;
import com.boxoffice.dao.MovieDao;
import com.boxoffice.dto.BoxOfficeRow;
import com.boxoffice.dto.CompareMovie;
import com.boxoffice.dto.ComparePage;
import com.boxoffice.dto.CompareRow;
import com.boxoffice.dto.Milestone;
import com.boxoffice.dto.Movie;
import com.boxoffice.dto.MovieDetailPage;
import com.boxoffice.dto.MovieRow;
import com.boxoffice.dto.MovieSearch;
import com.boxoffice.dto.TrendRow;
import com.boxoffice.util.DBUtil;

/**
 * 흥행 비교 (06_compare, FR-08). 개봉한 날(또는 이번 재개봉 첫날)을 1일차로 맞춰 2~3편을 나란히 놓는다.
 * 저장된 자료만 읽는다.
 */
public class CompareService {

    /** 가로축은 여기까지 (H5) */
    static final int MAX_NTH = 60;
    private static final int[] NTH_ROWS = {1, 3, 7, 14, 30};
    private static final int MAX_CODES_LENGTH = 200;
    private static final int MAX_RESULTS = 10;

    private final MovieDao movieDao = new MovieDao();
    private final BoxOfficeDao boxOfficeDao = new BoxOfficeDao();

    public ComparePage load(String codesParam, String metric, String q) throws SQLException {
        ComparePage page = new ComparePage();
        if ("cnt".equals(metric) || "rank".equals(metric)) {
            page.setMetric(metric);
        }
        try (Connection conn = DBUtil.getConnection()) {
            LocalDate latest = boxOfficeDao.findLastDay(conn);
            pick(page, conn, codesParam, latest);
            if (!page.isFull()) {
                search(page, conn, q);
            }
            if (page.getMovies().isEmpty() && latest != null) {
                addExamples(page, conn, latest);
            }
        }
        if (page.isReady()) {
            fillTables(page);
        }
        return page;
    }

    /** 주소의 codes를 다듬는다 — 숫자 8자리만, 겹치는 것은 한 번만, 순서는 그대로 (EX-10) */
    static List<String> cleanCodes(String codesParam) {
        Set<String> codes = new LinkedHashSet<>();
        String text = codesParam == null ? "" : codesParam;
        if (text.length() > MAX_CODES_LENGTH) {
            text = text.substring(0, MAX_CODES_LENGTH);
        }
        for (String code : text.split(",")) {
            if (code.strip().matches("[0-9]{8}")) {
                codes.add(code.strip());
            }
        }
        return new ArrayList<>(codes);
    }

    private void pick(ComparePage page, Connection conn, String codesParam, LocalDate latest) throws SQLException {
        int missing = 0;
        int over = 0;
        for (String code : cleanCodes(codesParam)) {
            if (page.isFull()) {
                over++;  // 버릴 영화는 읽지 않는다 (V4)
                continue;
            }
            Movie movie = movieDao.findByCode(conn, code);
            List<TrendRow> days = movie == null ? new ArrayList<>() : boxOfficeDao.findByMovie(conn, code);
            if (days.isEmpty()) {
                missing++;
            } else {
                LocalDate first = days.get(0).getDay();
                LocalDate open = movie.getOpenDt();
                LocalDate from = open != null && open.isBefore(first) && !ReleaseDay.isReissue(open, first) ? open : first;
                List<LocalDate> stored = boxOfficeDao.findDays(conn, from, latest);
                page.getMovies().add(toMovie(movie, days, stored, latest));
                page.setAnyMissing(page.isAnyMissing() || hasMissing(page.getMovies().get(page.getMovies().size() - 1), stored, latest));
            }
        }
        if (missing > 0) {
            page.getNotices().add("찾을 수 없는 영화 " + missing + "편은 뺐어요.");
        }
        if (over > 0) {
            page.getNotices().add("3편까지 비교할 수 있어 뒤의 " + over + "편은 뺐어요.");
        }
        if (page.getMovies().isEmpty() && codesParam != null && !codesParam.isBlank() && missing == 0) {
            page.getNotices().add("고른 영화를 알아볼 수 없어요.");
        }
    }

    /** DB 없이 확인할 수 있게 나눔 (src/test) */
    static CompareMovie toMovie(Movie movie, List<TrendRow> days, List<LocalDate> stored, LocalDate latest) {
        MovieDetailPage detail = MovieService.build(movie, days, stored, latest);
        CompareMovie m = new CompareMovie(movie);
        m.setLatest(latest);
        m.setAudiAcc(detail.getAudiAcc());
        m.setReissue(detail.isReissue());
        m.setMilestones(MilestoneRule.of(detail.getTrend()));

        // 두 번 재개봉했으면 마지막 재개봉만 — 앞의 것과 N일차가 겹치기 때문 (H6)
        TrendRow last = days.get(days.size() - 1);
        LocalDate start = last.getDay().minusDays(last.getNth() - 1);
        m.setStartDay(start);
        m.setNowNth(ChronoUnit.DAYS.between(start, latest) + 1);
        boolean later = false;
        for (TrendRow row : days) {
            if (row.getNth() < 1 || !row.getDay().minusDays(row.getNth() - 1).equals(start)) {
                continue;
            }
            if (row.getNth() > MAX_NTH) {
                later = true;
            } else {
                m.getByNth().put((int) row.getNth(), row);
            }
        }
        if (m.isReissue()) {
            m.getNotes().add("재개봉작이라 누적 관객은 첫 개봉 때 포함");
        }
        if (m.getByNth().isEmpty()) {
            m.getNotes().add("저장된 자료에 1~" + MAX_NTH + "일차의 순위 기록이 없어요");
        } else if (later) {
            m.getNotes().add(MAX_NTH + "일차 뒤는 빠져 있어요");
        }
        return m;
    }

    private static boolean hasMissing(CompareMovie m, List<LocalDate> storedDays, LocalDate latest) {
        Set<LocalDate> stored = new HashSet<>(storedDays);
        m.setStored(stored);
        for (int n = 1; n <= MAX_NTH; n++) {
            LocalDate day = m.getStartDay().plusDays(n - 1);
            if (!day.isAfter(latest) && !stored.contains(day)) {
                return true;
            }
        }
        return false;
    }

    private void search(ComparePage page, Connection conn, String q) throws SQLException {
        MovieSearch search = MovieSearch.of(q, null, null, null, null, null);
        page.setQ(search.getQ());
        if (search.getCompactQ().isEmpty()) {
            return;
        }
        page.setFound(movieDao.count(conn, search));
        page.setResults(movieDao.search(conn, search, MAX_RESULTS, 0));
    }

    /** 예시 3줄 (H11) — 모두 저장된 자료에서 뽑는다. 두 편이 안 되는 줄은 빠진다 */
    private void addExamples(ComparePage page, Connection conn, LocalDate latest) throws SQLException {
        List<MovieRow> top = new ArrayList<>();
        for (BoxOfficeRow row : boxOfficeDao.findByDate(conn, latest)) {
            if (top.size() < ComparePage.MAX) {
                MovieRow m = new MovieRow();
                m.setMovieCd(row.getMovieCd());
                m.setMovieNm(row.getMovieNm());
                top.add(m);
            }
        }
        addExample(page, "지금 1~3위", top);

        LocalDate month = latest.withDayOfMonth(1);
        List<MovieRow> months = new ArrayList<>(movieDao.findOpened(conn, month, latest, 1));
        months.addAll(movieDao.findOpened(conn, month.minusMonths(1), month.minusDays(1), 1));
        addExample(page, "이번 달·지난달 개봉작 1위", months);

        LocalDate sameDay = movieDao.findSharedOpenDay(conn, latest);
        if (sameDay != null) {
            addExample(page, String.format("같은 날 개봉한 두 편 (%02d.%02d)", sameDay.getMonthValue(), sameDay.getDayOfMonth()),
                    movieDao.findOpened(conn, sameDay, sameDay, 2));
        }
    }

    private static void addExample(ComparePage page, String title, List<MovieRow> movies) {
        if (movies.size() < 2) {
            return;
        }
        List<String> names = new ArrayList<>();
        List<String> codes = new ArrayList<>();
        for (MovieRow m : movies) {
            names.add(m.getMovieNm());
            codes.add(m.getMovieCd());
        }
        page.getExamples().add(new ComparePage.Example(title, String.join(" · ", names), String.join(",", codes)));
    }

    static void fillTables(ComparePage page) {
        for (int n : NTH_ROWS) {
            page.getNthRows().add(nthRow(page, n));
        }
        long end = 1;
        for (CompareMovie m : page.getMovies()) {
            end = Math.max(end, Math.min(MAX_NTH, m.getNowNth()));
        }
        for (int n = 1; n <= end; n++) {
            page.getAllRows().add(nthRow(page, n));
        }
        for (int i = 0; i < Milestone.LEVELS.length; i++) {
            CompareRow row = mileRow(page, i);
            if (row != null) {
                page.getMileRows().add(row);
            }
        }
    }

    private static CompareRow nthRow(ComparePage page, int n) {
        CompareRow row = new CompareRow(n + "일차");
        for (CompareMovie m : page.getMovies()) {
            TrendRow day = m.getByNth().get(n);
            if (day == null) {
                row.getCells().add(new CompareRow.Cell(null, m.whyEmpty(n), null));
                continue;
            }
            int value = "cnt".equals(page.getMetric()) ? day.getAudiCnt() : "rank".equals(page.getMetric()) ? day.getRank() : day.getAudiAcc();
            row.getCells().add(new CompareRow.Cell(value, "rank".equals(page.getMetric()) ? value + "위" : String.format("%,d", value), null));
        }
        return row;
    }

    /** 돌파까지 걸린 날 한 줄. 아무도 못 넘은 기준이면 null. 가장 빠른 값을 굵게 — 재개봉작은 빼고 고른다 */
    private static CompareRow mileRow(ComparePage page, int index) {
        CompareRow row = new CompareRow(page.getMovies().get(0).getMilestones().get(index).getLevelText());
        boolean any = false;
        CompareRow.Cell best = null;
        for (CompareMovie m : page.getMovies()) {
            Milestone ms = m.getMilestones().get(index);
            any = any || ms.isPassed();
            if (!ms.isDone()) {
                row.getCells().add(new CompareRow.Cell(null, ms.getStateText(), null));
                continue;
            }
            CompareRow.Cell cell = new CompareRow.Cell((int) ms.getNth(), (m.isReissue() ? "재개봉 " : "") + ms.getDayText(), ms.getDateText());
            row.getCells().add(cell);
            if (!m.isReissue() && ms.getNth() > 0 && (best == null || ms.getNth() < best.getValue())) {
                best = cell;
            }
        }
        if (best != null) {
            for (CompareRow.Cell cell : row.getCells()) {
                // 같은 일차면 둘 다
                cell.setBest(best.getText().equals(cell.getText()));
            }
        }
        return any ? row : null;
    }
}
