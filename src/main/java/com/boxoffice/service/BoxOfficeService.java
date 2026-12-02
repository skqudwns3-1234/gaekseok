package com.boxoffice.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.boxoffice.dao.BoxOfficeDao;
import com.boxoffice.dao.MovieDao;
import com.boxoffice.dto.BoxOfficePage;
import com.boxoffice.dto.BoxOfficeRow;
import com.boxoffice.dto.FillResult;
import com.boxoffice.dto.Milestone;
import com.boxoffice.dto.MilestoneNews;
import com.boxoffice.dto.Movie;
import com.boxoffice.dto.MovieDetailPage;
import com.boxoffice.dto.TrendRow;
import com.boxoffice.util.DBUtil;

/**
 * 홈·날짜별 박스오피스 (02_boxoffice, FR-02·04·05·17).
 * 볼 날짜를 정하고 → 없으면 받아 보고 → 그날 10줄에 전날 비교·N일차·역주행을 붙여 화면 하나로 묶는다.
 */
public class BoxOfficeService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    /** 역주행 (E5): 개봉 15일차부터 1년 안, 관객이 늘고, 2계단 이상 올라 5위 안 */
    private static final int COMEBACK_MIN_DAYS = 14;
    private static final int COMEBACK_MIN_UP = 2;
    private static final int COMEBACK_MAX_RANK = 5;

    /** 홈에 보이는 최근 돌파 수 (H9) */
    private static final int NEWS = 3;

    private final CollectService collectService;
    private final BoxOfficeDao boxOfficeDao = new BoxOfficeDao();
    private final MovieDao movieDao = new MovieDao();

    public BoxOfficeService() {
        this(new CollectService());
    }

    /** 확인용 (src/test) */
    BoxOfficeService(CollectService collectService) {
        this.collectService = collectService;
    }

    /**
     * @param dateParam 주소의 date 값 (yyyy-MM-dd). 없거나 비면 볼 수 있는 마지막 날
     */
    public BoxOfficePage load(String dateParam) throws SQLException {
        BoxOfficePage page = new BoxOfficePage();
        LocalDate first = firstStoredDay();
        if (first == null) {
            page.setEmptyTitle("아직 저장된 박스오피스가 없어요.");
            page.setEmptyText("자료를 받은 뒤 다시 열어 주세요.");
            return page;
        }
        LocalDate latest = lastStoredDay();
        // 보통은 받을 수 있는 마지막 날. PC 시계가 뒤로 가도 저장된 자료는 볼 수 있게 더 늦은 쪽
        LocalDate end = lastDay().isAfter(latest) ? lastDay() : latest;
        page.setFirstDay(first);
        page.setLastDay(end);
        page.setLatestStored(latest);

        LocalDate picked = parse(dateParam);
        String reason = whyNotPicked(dateParam, picked, first, end);
        boolean keep = picked != null && reason == null;
        LocalDate day = end;
        if (keep) {
            day = picked;
        } else if (picked != null && picked.isBefore(first)) {
            day = first;
        }

        // 사람이 고른 날은 그날만, 기본 화면은 최근 빈 날까지 (S1)
        boolean defaultDay = !keep && day.equals(end);
        FillResult fill = defaultDay ? collectService.fillRecent(day, first) : collectService.fillDay(day);
        // 받을 수 있는 날짜가 아니어도 저장돼 있을 수는 있다 (시계가 뒤로 간 경우)
        boolean stored = fill.isStored() || (fill == FillResult.OUT_OF_RANGE && !day.isAfter(latest));
        if (!stored && keep) {
            // 사람이 고른 날짜는 다른 날짜로 바꾸지 않는다 — 이전·다음으로 계속 움직일 수 있게
            boolean busy = fill == FillResult.BUSY;
            page.setDay(day);
            page.setEmptyTitle(busy ? "지금 다른 자료를 받는 중이에요." : DAY.format(day) + " 자료를 지금 받을 수 없어요.");
            page.setEmptyText(busy ? "끝난 뒤 다시 열어 주세요." : "잠시 뒤 다시 열어 주세요.");
            return page;
        }
        if (!stored) {
            String why = fill == FillResult.BUSY ? "지금 새 자료를 받는 중이에요." : "지금은 새 자료를 받을 수 없어요.";
            day = latest;
            page.setNotice((reason == null ? "" : reason + " ") + why + " 저장된 " + DAY.format(day) + " 자료를 보여 드려요.");
        } else if (reason != null) {
            page.setNotice(reason + " " + DAY.format(day) + " 자료를 보여 드려요.");
        }
        page.setDay(day);
        fillRows(page, readDay(day));
        return page;
    }

    /** 최근 관객 돌파 (FR-09). 홈에서만 부른다 — 영화마다 흥행 추이를 읽어 계산하므로 몇 편만 */
    public List<MilestoneNews> recentMilestones() throws SQLException {
        List<MilestoneNews> all = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection()) {
            LocalDate latest = boxOfficeDao.findLastDay(conn);
            for (String code : boxOfficeDao.findRecentPassed(conn, NEWS)) {
                Movie movie = movieDao.findByCode(conn, code);
                List<TrendRow> days = boxOfficeDao.findByMovie(conn, code);
                List<LocalDate> stored = boxOfficeDao.findDays(conn, days.get(0).getDay(), latest);
                MovieDetailPage detail = MovieService.build(movie, days, stored, latest);
                for (Milestone m : detail.getMilestones()) {
                    if (m.isDone()) {
                        all.add(new MilestoneNews(code, movie.getMovieNm(), m, detail.isReissue()));
                    }
                }
            }
        }
        return latestNews(all);
    }

    /** 최근 것부터 3건. 같은 날이면 큰 기준부터 */
    static List<MilestoneNews> latestNews(List<MilestoneNews> all) {
        List<MilestoneNews> rest = new ArrayList<>(all);
        List<MilestoneNews> news = new ArrayList<>();
        while (news.size() < NEWS && !rest.isEmpty()) {
            MilestoneNews best = rest.get(0);
            for (MilestoneNews n : rest) {
                int c = n.getMilestone().getDay().compareTo(best.getMilestone().getDay());
                if (c > 0 || (c == 0 && n.getMilestone().getLevel() > best.getMilestone().getLevel())) {
                    best = n;
                }
            }
            news.add(best);
            rest.remove(best);
        }
        return news;
    }

    private static LocalDate parse(String dateParam) {
        if (dateParam == null || dateParam.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(dateParam.strip());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** 고른 날짜를 그대로 보여 줄 수 없는 이유. 그대로 되거나 고르지 않았으면 null */
    private String whyNotPicked(String dateParam, LocalDate picked, LocalDate first, LocalDate end) {
        if (picked == null) {
            return dateParam == null || dateParam.isBlank() ? null : "날짜를 알아볼 수 없어요.";
        }
        if (picked.isAfter(end)) {
            return picked.equals(today().minusDays(1)) ? "어제 자료는 낮 12시 뒤에 볼 수 있어요." : "아직 집계 전이에요.";
        }
        return picked.isBefore(first) ? DAY.format(first) + "부터 볼 수 있어요." : null;
    }

    private void fillRows(BoxOfficePage page, Day data) {
        Map<Integer, Integer> sameRank = new HashMap<>();
        for (BoxOfficeRow row : data.rows) {
            sameRank.merge(row.getRank(), 1, Integer::sum);
        }
        for (BoxOfficeRow row : data.rows) {
            LocalDate base = data.reissueStarts.getOrDefault(row.getMovieCd(), row.getFirstTopDt());
            ReleaseDay release = ReleaseDay.of(row.getOpenDt(), base, page.getDay());
            row.setTied(sameRank.get(row.getRank()) > 1);
            row.setReissue(release.getKind() == ReleaseDay.Kind.REISSUE);
            row.setDayText(release.getText());
            row.setHeroDayText(release.getHeroText());
            row.setComeback(isComeback(row, release, page.getDay()));
        }
        page.setRows(data.rows);
        page.setTopDirectors(data.directors);
        page.setTopGenres(data.genres);

        page.setComparable(!data.previous.isEmpty());
        if (page.isComparable()) {
            Set<String> before = codes(data.previous);
            Set<String> now = codes(data.rows);
            data.rows.stream().filter(r -> !before.contains(r.getMovieCd())).forEach(page.getEntered()::add);
            data.previous.stream().filter(r -> !now.contains(r.getMovieCd())).forEach(page.getLeft()::add);
        }
    }

    private static Set<String> codes(List<BoxOfficeRow> rows) {
        Set<String> codes = new HashSet<>();
        rows.forEach(r -> codes.add(r.getMovieCd()));
        return codes;
    }

    /** 역주행인가 (E5, FR-17). 재개봉·개봉 전·개봉일 미상·NEW는 아니다 */
    static boolean isComeback(BoxOfficeRow row, ReleaseDay release, LocalDate day) {
        if (release.getKind() != ReleaseDay.Kind.NORMAL || row.isNewEntry()) {
            return false;
        }
        LocalDate open = row.getOpenDt();
        return ChronoUnit.DAYS.between(open, day) >= COMEBACK_MIN_DAYS
                && !day.isAfter(open.plusYears(1))
                && row.getRankInten() >= COMEBACK_MIN_UP
                && row.getRank() <= COMEBACK_MAX_RANK
                && row.getAudiInten() != null && row.getAudiInten() > 0;
    }

    // ---------- 아래는 확인할 때 바꿔 끼울 수 있게 protected (src/test) ----------

    protected LocalDate lastDay() {
        return CollectService.lastDay();
    }

    protected LocalDate today() {
        return LocalDate.now(CollectService.SEOUL);
    }

    protected LocalDate firstStoredDay() throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return boxOfficeDao.findFirstDay(conn);
        }
    }

    protected LocalDate lastStoredDay() throws SQLException {
        try (Connection conn = DBUtil.getConnection()) {
            return boxOfficeDao.findLastDay(conn);
        }
    }

    /** 그날·전날 순위와 1위의 장르·감독을 연결 하나로 읽는다 */
    protected Day readDay(LocalDate day) throws SQLException {
        Day data = new Day();
        try (Connection conn = DBUtil.getConnection()) {
            data.rows = boxOfficeDao.findByDate(conn, day);
            data.previous = boxOfficeDao.findByDate(conn, day.minusDays(1));
            if (!data.rows.isEmpty()) {
                String top = data.rows.get(0).getMovieCd();
                data.genres = movieDao.findGenres(conn, top);
                data.directors = movieDao.findDirectors(conn, top);
            }
            for (BoxOfficeRow row : data.rows) {
                // 재개봉작만 — 하루에 많아야 몇 편이라 영화마다 읽는다 (F9)
                if (ReleaseDay.isReissue(row.getOpenDt(), row.getFirstTopDt())) {
                    Set<LocalDate> stored = new HashSet<>(boxOfficeDao.findDays(conn, row.getFirstTopDt(), day));
                    data.reissueStarts.put(row.getMovieCd(), ReleaseDay.reissueStart(boxOfficeDao.findTopDays(conn, row.getMovieCd(), day), stored));
                }
            }
        }
        return data;
    }

    /** 하루 화면에 필요한 자료 묶음 */
    protected static class Day {
        List<BoxOfficeRow> rows = new ArrayList<>();
        List<BoxOfficeRow> previous = new ArrayList<>();
        List<String> genres = new ArrayList<>();
        List<String> directors = new ArrayList<>();
        Map<String, LocalDate> reissueStarts = new HashMap<>();  // 재개봉작의 이번 재개봉 첫날
    }
}
