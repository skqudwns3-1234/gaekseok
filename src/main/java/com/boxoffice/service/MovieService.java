package com.boxoffice.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.boxoffice.dao.BoxOfficeDao;
import com.boxoffice.dao.MovieDao;
import com.boxoffice.dto.Movie;
import com.boxoffice.dto.MovieDetailPage;
import com.boxoffice.dto.MovieListPage;
import com.boxoffice.dto.MovieSearch;
import com.boxoffice.dto.TrendRow;
import com.boxoffice.util.DBUtil;

/** 영화 찾기·영화 상세 (03_movies, FR-06·07). 저장된 자료만 읽는다 — KOBIS를 부르지 않는다 */
public class MovieService {

    private final MovieDao movieDao = new MovieDao();
    private final BoxOfficeDao boxOfficeDao = new BoxOfficeDao();

    /** 영화 찾기. 조건에 맞는 편수를 먼저 세고 그 쪽의 20편만 읽는다 */
    public MovieListPage list(MovieSearch search) throws SQLException {
        MovieListPage page = new MovieListPage(search);
        try (Connection conn = DBUtil.getConnection()) {
            page.setGenres(movieDao.findAllGenres(conn));
            page.setNations(movieDao.findAllNations(conn));
            page.setYears(movieDao.findAllYears(conn));
            dropUnknown(page);

            page.setTotal(movieDao.count(conn, search));
            if (search.getPage() > page.getLastPage()) {
                search.setPage(page.getLastPage());
            }
            int offset = (search.getPage() - 1) * MovieListPage.PAGE_SIZE;
            page.setRows(movieDao.search(conn, search, MovieListPage.PAGE_SIZE, offset));
        }
        return page;
    }

    /** 목록에 없는 장르·국가·연도(주소를 손으로 고친 것)는 조건에서 뺀다 (EX-21) */
    static void dropUnknown(MovieListPage page) {
        MovieSearch s = page.getSearch();
        if (!page.getGenres().contains(s.getGenre())) {
            s.setGenre("");
        }
        if (!page.getNations().contains(s.getNation())) {
            s.setNation("");
        }
        if (!MovieSearch.YEAR_NONE.equals(s.getYear()) && !page.getYears().contains(s.getYear())) {
            s.setYear("");
        }
    }

    /** 영화 상세. 코드 모양이 다르거나 없는 영화면 null (EX-09) */
    public MovieDetailPage detail(String code) throws SQLException {
        if (code == null || !code.matches("[0-9]{8}")) {
            return null;
        }
        try (Connection conn = DBUtil.getConnection()) {
            Movie movie = movieDao.findByCode(conn, code);
            if (movie == null) {
                return null;
            }
            List<TrendRow> days = boxOfficeDao.findByMovie(conn, code);
            if (days.isEmpty()) {
                return null;  // 박스오피스 줄이 있어야 저장되는 영화라 보통은 없다
            }
            LocalDate latest = boxOfficeDao.findLastDay(conn);
            List<LocalDate> stored = boxOfficeDao.findDays(conn, days.get(0).getDay(), latest);
            return build(movie, days, stored, latest);
        }
    }

    /** DB 없이 확인할 수 있게 나눔 (src/test) */
    static MovieDetailPage build(Movie movie, List<TrendRow> days, List<LocalDate> storedDays, LocalDate latest) {
        MovieDetailPage page = new MovieDetailPage();
        page.setMovie(movie);
        page.setLatestStored(latest);
        page.setDays(days.size());
        page.setBestRank(days.get(0).getRank());

        Set<LocalDate> stored = new HashSet<>(storedDays);
        LocalDate first = days.get(0).getDay();
        boolean reissue = ReleaseDay.isReissue(movie.getOpenDt(), first);
        page.setReissue(reissue);

        List<TrendRow> trend = new ArrayList<>();
        LocalDate base = first;
        LocalDate before = null;
        for (TrendRow row : days) {
            LocalDate day = row.getDay();
            if (before != null && before.plusDays(1).isBefore(day)) {
                int calendar = (int) ChronoUnit.DAYS.between(before, day) - 1;
                int known = ReleaseDay.storedBetween(before, day, stored);
                trend.add(TrendRow.gap(before.plusDays(1), day.minusDays(1), calendar, known < calendar));
                if (reissue && known > ReleaseDay.REISSUE_REST) {
                    base = day;
                }
            }
            ReleaseDay release = ReleaseDay.of(movie.getOpenDt(), base, day);
            row.setDayText(release.getText());
            row.setNth(release.getNth());
            trend.add(row);
            before = day;

            page.setAudiAcc(Math.max(page.getAudiAcc(), row.getAudiAcc()));
            page.setBestRank(Math.min(page.getBestRank(), row.getRank()));
            page.setMaxScreens(Math.max(page.getMaxScreens(), row.getScrnCnt()));
            page.setLastTopDay(day);
            if (day.equals(latest)) {
                page.setNowRank(row.getRank());
                page.setHeroDayText(release.getHeroText());
            }
        }
        page.setTrend(trend);
        page.setMilestones(MilestoneRule.of(trend));
        return page;
    }
}
