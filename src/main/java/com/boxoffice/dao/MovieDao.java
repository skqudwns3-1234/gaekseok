package com.boxoffice.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.DailyBoxOffice;
import com.boxoffice.dto.Movie;
import com.boxoffice.dto.MovieRow;
import com.boxoffice.dto.MovieSearch;

/**
 * movies와 자식 표 3개 (01_collect·02_boxoffice·03_movies). 연결은 서비스에서 받는다 —
 * 여러 DAO를 한 트랜잭션으로 묶으려면 같은 연결을 써야 하고, 커밋·되돌리기는 서비스가 정하기 때문.
 */
public class MovieDao {

    // 이미 있는 영화면 아무것도 바꾸지 않는다 (자기 값을 그대로 넣음)
    private static final String INSERT_BASIC =
            "INSERT INTO movies (movie_cd, movie_nm, open_dt) VALUES (?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE movie_cd = movie_cd";

    // 개봉일은 박스오피스 값을 지키고 비었을 때만 상세 값으로 (D11), 제목은 상세 제목으로 (D13)
    private static final String UPDATE_DETAIL =
            "UPDATE movies SET movie_nm = ?, movie_nm_en = ?, open_dt = COALESCE(open_dt, ?), prdt_year = ?, show_tm = ?, "
            + "type_nm = ?, prdt_stat_nm = ?, watch_grade_nm = ?, detail_loaded = ? WHERE movie_cd = ?";

    private static final String GENRES = "SELECT genre_nm FROM movie_genres WHERE movie_cd = ? ORDER BY seq";
    private static final String DIRECTORS = "SELECT director_nm FROM movie_directors WHERE movie_cd = ? ORDER BY seq";

    private static final String NATIONS = "SELECT nation_nm FROM movie_nations WHERE movie_cd = ? ORDER BY seq";

    private static final String BY_CODE =
            "SELECT movie_cd, movie_nm, movie_nm_en, open_dt, prdt_year, show_tm, type_nm, prdt_stat_nm, watch_grade_nm, detail_loaded "
            + "FROM movies WHERE movie_cd = ?";

    private static final String ALL_GENRES = "SELECT DISTINCT genre_nm FROM movie_genres ORDER BY genre_nm";
    private static final String ALL_NATIONS = "SELECT DISTINCT nation_nm FROM movie_nations ORDER BY nation_nm";
    private static final String ALL_YEARS =
            "SELECT DISTINCT YEAR(open_dt) FROM movies WHERE open_dt IS NOT NULL ORDER BY 1 DESC";

    // 누적·최고 순위·일수는 영화마다 박스오피스 줄을 모아 계산한다 (D6 계산값은 저장하지 않음)
    private static final String SEARCH_FROM =
            " FROM movies m JOIN (SELECT movie_cd, MAX(audi_acc) AS acc, MIN(rank_no) AS best, COUNT(*) AS days "
            + "FROM daily_box_offices GROUP BY movie_cd) s ON s.movie_cd = m.movie_cd";

    private static final String OPENED =
            "SELECT m.movie_cd, m.movie_nm, MAX(d.audi_acc) AS acc FROM movies m JOIN daily_box_offices d ON d.movie_cd = m.movie_cd "
            + "WHERE m.open_dt BETWEEN ? AND ? GROUP BY m.movie_cd, m.movie_nm ORDER BY acc DESC, m.movie_cd LIMIT ?";
    private static final String SHARED_OPEN_DAY =
            "SELECT m.open_dt FROM movies m WHERE m.open_dt <= ? GROUP BY m.open_dt HAVING COUNT(*) >= 2 ORDER BY m.open_dt DESC LIMIT 1";

    private static final String NO_DETAIL_ALL =
            "SELECT movie_cd FROM movies WHERE detail_loaded = FALSE ORDER BY movie_cd";

    private static final String NO_DETAIL_OF_DAY =
            "SELECT m.movie_cd FROM movies m JOIN daily_box_offices d ON d.movie_cd = m.movie_cd "
            + "WHERE d.target_dt = ? AND m.detail_loaded = FALSE ORDER BY d.rank_no";

    /** 박스오피스에 처음 나온 영화의 기본 줄. 박스오피스 줄이 FK로 가리키므로 먼저 넣는다 */
    public void insertBasic(Connection conn, List<DailyBoxOffice> rows) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_BASIC)) {
            for (DailyBoxOffice row : rows) {
                ps.setString(1, row.getMovieCd());
                ps.setString(2, row.getMovieNm());
                ps.setObject(3, row.getOpenDt(), Types.DATE);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<String> findWithoutDetail(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(NO_DETAIL_ALL)) {
            return codes(ps);
        }
    }

    public List<String> findWithoutDetail(Connection conn, LocalDate day) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(NO_DETAIL_OF_DAY)) {
            ps.setObject(1, day);
            return codes(ps);
        }
    }

    /** 장르 이름, KOBIS가 준 순서 (02_boxoffice) */
    public List<String> findGenres(Connection conn, String movieCd) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(GENRES)) {
            ps.setString(1, movieCd);
            return codes(ps);
        }
    }

    public List<String> findDirectors(Connection conn, String movieCd) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(DIRECTORS)) {
            ps.setString(1, movieCd);
            return codes(ps);
        }
    }

    /** 그 기간에 개봉한 영화, 누적 관객 많은 순 (06_compare 예시) */
    public List<MovieRow> findOpened(Connection conn, LocalDate from, LocalDate to, int limit) throws SQLException {
        List<MovieRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(OPENED)) {
            ps.setObject(1, from);
            ps.setObject(2, to);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MovieRow row = new MovieRow();
                    row.setMovieCd(rs.getString("movie_cd"));
                    row.setMovieNm(rs.getString("movie_nm"));
                    row.setAudiAcc(rs.getInt("acc"));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    /** 두 편 이상이 같이 개봉한 가장 최근 날. 없으면 null */
    public LocalDate findSharedOpenDay(Connection conn, LocalDate until) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SHARED_OPEN_DAY)) {
            ps.setObject(1, until);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getObject(1, LocalDate.class) : null;
            }
        }
    }

    public List<String> findAllGenres(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(ALL_GENRES)) {
            return codes(ps);
        }
    }

    public List<String> findAllNations(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(ALL_NATIONS)) {
            return codes(ps);
        }
    }

    public List<String> findAllYears(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(ALL_YEARS)) {
            return codes(ps);
        }
    }

    /** 영화 하나와 장르·국가·감독. 없으면 null (03_movies) */
    public Movie findByCode(Connection conn, String movieCd) throws SQLException {
        Movie movie = new Movie();
        try (PreparedStatement ps = conn.prepareStatement(BY_CODE)) {
            ps.setString(1, movieCd);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                movie.setMovieCd(rs.getString("movie_cd"));
                movie.setMovieNm(rs.getString("movie_nm"));
                movie.setMovieNmEn(rs.getString("movie_nm_en"));
                movie.setOpenDt(rs.getObject("open_dt", LocalDate.class));
                movie.setPrdtYear(rs.getObject("prdt_year", Integer.class));
                movie.setShowTm(rs.getObject("show_tm", Integer.class));
                movie.setTypeNm(rs.getString("type_nm"));
                movie.setPrdtStatNm(rs.getString("prdt_stat_nm"));
                movie.setWatchGradeNm(rs.getString("watch_grade_nm"));
                movie.setDetailLoaded(rs.getBoolean("detail_loaded"));
            }
        }
        movie.setGenres(findGenres(conn, movieCd));
        movie.setDirectors(findDirectors(conn, movieCd));
        try (PreparedStatement ps = conn.prepareStatement(NATIONS)) {
            ps.setString(1, movieCd);
            movie.setNations(codes(ps));
        }
        return movie;
    }

    /** 조건에 맞는 영화 수 (03_movies, FR-06) */
    public int count(Connection conn, MovieSearch search) throws SQLException {
        List<String> values = new ArrayList<>();
        String sql = "SELECT COUNT(*)" + SEARCH_FROM + where(search, values);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            setAll(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** 조건에 맞는 영화를 limit편만. 마지막에 제목·코드까지 정렬해 쪽이 바뀌어도 겹치거나 빠지지 않는다 */
    public List<MovieRow> search(Connection conn, MovieSearch search, int limit, int offset) throws SQLException {
        List<String> values = new ArrayList<>();
        String sql = "SELECT m.movie_cd, m.movie_nm, m.open_dt, s.acc, s.best, s.days, "
                + "(SELECT GROUP_CONCAT(g.genre_nm ORDER BY g.seq SEPARATOR ', ') FROM movie_genres g WHERE g.movie_cd = m.movie_cd) AS genres, "
                + "(SELECT GROUP_CONCAT(n.nation_nm ORDER BY n.seq SEPARATOR ', ') FROM movie_nations n WHERE n.movie_cd = m.movie_cd) AS nations"
                + SEARCH_FROM + where(search, values) + " ORDER BY " + orderBy(search.getSort()) + ", m.movie_nm, m.movie_cd LIMIT ? OFFSET ?";
        List<MovieRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = setAll(ps, values);
            ps.setInt(i, limit);
            ps.setInt(i + 1, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MovieRow row = new MovieRow();
                    row.setMovieCd(rs.getString("movie_cd"));
                    row.setMovieNm(rs.getString("movie_nm"));
                    row.setOpenDt(rs.getObject("open_dt", LocalDate.class));
                    row.setGenres(rs.getString("genres"));
                    row.setNations(rs.getString("nations"));
                    row.setAudiAcc(rs.getInt("acc"));
                    row.setBestRank(rs.getInt("best"));
                    row.setDays(rs.getInt("days"));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    /** 고른 조건만 붙인다. 값은 모두 ?로 두고 values에 순서대로 담는다 — 입력을 SQL에 이어 붙이지 않는다 (NFR-02) */
    private static String where(MovieSearch search, List<String> values) {
        StringBuilder sb = new StringBuilder(" WHERE 1 = 1");
        if (!search.getCompactQ().isEmpty()) {
            // 띄어쓰기와 기호를 빼고 비교 (F2, T1). 대소문자는 정렬 규칙(ai_ci)이 무시한다
            sb.append(" AND (").append(compact("m.movie_nm")).append(" LIKE ? ESCAPE '!' OR ")
                    .append(compact("m.movie_nm_en")).append(" LIKE ? ESCAPE '!')");
            values.add(search.getLikeValue());
            values.add(search.getLikeValue());
        }
        if (!search.getGenre().isEmpty()) {
            sb.append(" AND EXISTS (SELECT 1 FROM movie_genres g WHERE g.movie_cd = m.movie_cd AND g.genre_nm = ?)");
            values.add(search.getGenre());
        }
        if (!search.getNation().isEmpty()) {
            sb.append(" AND EXISTS (SELECT 1 FROM movie_nations n WHERE n.movie_cd = m.movie_cd AND n.nation_nm = ?)");
            values.add(search.getNation());
        }
        if (MovieSearch.YEAR_NONE.equals(search.getYear())) {
            sb.append(" AND m.open_dt IS NULL");
        } else if (!search.getYear().isEmpty()) {
            sb.append(" AND YEAR(m.open_dt) = ?");
            values.add(search.getYear());
        }
        return sb.toString();
    }

    /** 제목 칸에서 띄어쓰기와 기호를 뺀 SQL. column은 이 클래스 안의 고정된 이름만 들어온다 */
    private static String compact(String column) {
        String sql = column;
        for (String mark : new String[] {" ", ":", ",", ".", "·", "~", "-"}) {
            sql = "REPLACE(" + sql + ", '" + mark + "', '')";
        }
        return sql;
    }

    /** 정해 둔 것 중에서만 고른다 — ORDER BY에는 ?를 쓸 수 없어 입력을 그대로 넣으면 안 된다 */
    private static String orderBy(String sort) {
        switch (sort) {
            case "open":
                return "m.open_dt IS NULL, m.open_dt DESC";
            case "rank":
                return "s.best, s.acc DESC";
            default:
                return "s.acc DESC";
        }
    }

    /** @return 다음 ? 번호 */
    private static int setAll(PreparedStatement ps, List<String> values) throws SQLException {
        int i = 1;
        for (String value : values) {
            ps.setString(i++, value);
        }
        return i;
    }

    /** 첫 칸만 모은 목록 */
    private List<String> codes(PreparedStatement ps) throws SQLException {
        List<String> codes = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                codes.add(rs.getString(1));
            }
        }
        return codes;
    }

    /** 상세 저장 — 자식 표 3개를 지우고 다시 넣고 영화 줄을 갱신한다. 트랜잭션은 서비스가 묶는다 (D1) */
    public void updateDetail(Connection conn, Movie movie) throws SQLException {
        replaceNames(conn, "movie_genres", "genre_nm", movie.getMovieCd(), movie.getGenres());
        replaceNames(conn, "movie_nations", "nation_nm", movie.getMovieCd(), movie.getNations());
        replaceNames(conn, "movie_directors", "director_nm", movie.getMovieCd(), movie.getDirectors());

        try (PreparedStatement ps = conn.prepareStatement(UPDATE_DETAIL)) {
            ps.setString(1, movie.getMovieNm());
            ps.setString(2, movie.getMovieNmEn());
            ps.setObject(3, movie.getOpenDt(), Types.DATE);
            ps.setObject(4, movie.getPrdtYear(), Types.SMALLINT);
            ps.setObject(5, movie.getShowTm(), Types.SMALLINT);
            ps.setString(6, movie.getTypeNm());
            ps.setString(7, movie.getPrdtStatNm());
            ps.setString(8, movie.getWatchGradeNm());
            ps.setBoolean(9, movie.isDetailLoaded());
            ps.setString(10, movie.getMovieCd());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("상세를 저장할 영화 줄이 없음: " + movie.getMovieCd());
            }
        }
    }

    /** table·column은 이 클래스 안의 고정된 이름만 들어온다 (사용자 입력이 아님) */
    private void replaceNames(Connection conn, String table, String column, String movieCd, List<String> names)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + table + " WHERE movie_cd = ?")) {
            ps.setString(1, movieCd);
            ps.executeUpdate();
        }
        if (names.isEmpty()) {
            return;
        }
        // DB는 대소문자·악센트만 다른 이름(Jose, José)을 같다고 본다 — 겹치면 먼저 온 것을 두고 넘어간다 (R4)
        String sql = "INSERT INTO " + table + " (movie_cd, " + column + ", seq) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE seq = seq";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int seq = 1;
            for (String name : names) {
                ps.setString(1, movieCd);
                ps.setString(2, name);
                ps.setInt(3, seq++);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
