package com.boxoffice.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.BoxOfficeRow;
import com.boxoffice.dto.CollectStatus;
import com.boxoffice.dto.DailyBoxOffice;
import com.boxoffice.dto.Milestone;
import com.boxoffice.dto.TrendRow;

/** daily_box_offices (01_collect·02_boxoffice). 연결은 서비스에서 받는다 */
public class BoxOfficeDao {

    private static final String EXISTS = "SELECT COUNT(*) FROM daily_box_offices WHERE target_dt = ?";

    private static final String INSERT =
            "INSERT INTO daily_box_offices (target_dt, movie_cd, rank_no, rank_inten, rank_old_and_new, "
            + "audi_cnt, audi_inten, audi_change, audi_acc, scrn_cnt, show_cnt, sales_amt, sales_share, sales_acc) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String STATUS =
            "SELECT (SELECT COUNT(DISTINCT target_dt) FROM daily_box_offices), "
            + "(SELECT MIN(target_dt) FROM daily_box_offices), (SELECT MAX(target_dt) FROM daily_box_offices), "
            + "(SELECT COUNT(*) FROM movies), (SELECT COUNT(*) FROM movies WHERE detail_loaded = FALSE)";

    // first_dt: 저장된 자료에서 그 영화가 처음 10위에 든 날 (BR-06). 공동 순위는 매출 많은 순 (BR-01, E6)
    private static final String FIND_BY_DATE =
            "SELECT d.rank_no, d.rank_inten, d.rank_old_and_new, d.audi_cnt, d.audi_inten, d.audi_acc, d.scrn_cnt, "
            + "m.movie_cd, m.movie_nm, m.open_dt, "
            + "(SELECT MIN(f.target_dt) FROM daily_box_offices f WHERE f.movie_cd = d.movie_cd) AS first_dt "
            + "FROM daily_box_offices d JOIN movies m ON m.movie_cd = d.movie_cd "
            + "WHERE d.target_dt = ? ORDER BY d.rank_no, d.audi_cnt DESC, d.sales_amt DESC, m.movie_cd";

    private static final String FIRST_DAY = "SELECT MIN(target_dt) FROM daily_box_offices";
    private static final String LAST_DAY = "SELECT MAX(target_dt) FROM daily_box_offices";
    private static final String DAYS = "SELECT DISTINCT target_dt FROM daily_box_offices WHERE target_dt BETWEEN ? AND ?";

    private static final String TOP_DAYS =
            "SELECT target_dt FROM daily_box_offices WHERE movie_cd = ? AND target_dt <= ? ORDER BY target_dt";
    private static final String BY_MOVIE =
            "SELECT target_dt, rank_no, audi_cnt, audi_acc, scrn_cnt FROM daily_box_offices WHERE movie_cd = ? ORDER BY target_dt";

    /** 이미 받은 날짜인가. 한 날짜의 10줄은 한 트랜잭션이라 한 줄이라도 있으면 다 있는 것 (D3) */
    public boolean existsDate(Connection conn, LocalDate day) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(EXISTS)) {
            ps.setObject(1, day);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    public void insertAll(Connection conn, List<DailyBoxOffice> rows) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
            for (DailyBoxOffice r : rows) {
                ps.setObject(1, r.getTargetDt());
                ps.setString(2, r.getMovieCd());
                ps.setInt(3, r.getRank());
                ps.setInt(4, r.getRankInten());
                ps.setString(5, r.getRankOldAndNew());
                ps.setInt(6, r.getAudiCnt());
                ps.setObject(7, r.getAudiInten(), Types.INTEGER);
                ps.setBigDecimal(8, r.getAudiChange());
                ps.setInt(9, r.getAudiAcc());
                ps.setInt(10, r.getScrnCnt());
                ps.setInt(11, r.getShowCnt());
                ps.setObject(12, r.getSalesAmt(), Types.BIGINT);
                ps.setBigDecimal(13, r.getSalesShare());
                ps.setObject(14, r.getSalesAcc(), Types.BIGINT);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** 그날 순위표. 자료가 없으면 빈 목록 */
    public List<BoxOfficeRow> findByDate(Connection conn, LocalDate day) throws SQLException {
        List<BoxOfficeRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(FIND_BY_DATE)) {
            ps.setObject(1, day);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BoxOfficeRow row = new BoxOfficeRow();
                    row.setRank(rs.getInt("rank_no"));
                    row.setRankInten(rs.getInt("rank_inten"));
                    row.setRankOldAndNew(rs.getString("rank_old_and_new"));
                    row.setAudiCnt(rs.getInt("audi_cnt"));
                    row.setAudiInten(rs.getObject("audi_inten", Integer.class));
                    row.setAudiAcc(rs.getInt("audi_acc"));
                    row.setScrnCnt(rs.getInt("scrn_cnt"));
                    row.setMovieCd(rs.getString("movie_cd"));
                    row.setMovieNm(rs.getString("movie_nm"));
                    row.setOpenDt(rs.getObject("open_dt", LocalDate.class));
                    row.setFirstTopDt(rs.getObject("first_dt", LocalDate.class));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    /** 저장된 가장 이른 날. 하나도 없으면 null */
    public LocalDate findFirstDay(Connection conn) throws SQLException {
        return day(conn, FIRST_DAY);
    }

    /** 저장된 가장 최근 날. 하나도 없으면 null */
    public LocalDate findLastDay(Connection conn) throws SQLException {
        return day(conn, LAST_DAY);
    }

    /** from~to 중 저장된 날 */
    public List<LocalDate> findDays(Connection conn, LocalDate from, LocalDate to) throws SQLException {
        List<LocalDate> days = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(DAYS)) {
            ps.setObject(1, from);
            ps.setObject(2, to);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    days.add(rs.getObject(1, LocalDate.class));
                }
            }
        }
        return days;
    }

    /** 그 영화가 10위 안에 든 날, until까지 이른 날부터 (03_movies F9) */
    public List<LocalDate> findTopDays(Connection conn, String movieCd, LocalDate until) throws SQLException {
        List<LocalDate> days = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(TOP_DAYS)) {
            ps.setString(1, movieCd);
            ps.setObject(2, until);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    days.add(rs.getObject(1, LocalDate.class));
                }
            }
        }
        return days;
    }

    /** 그 영화의 흥행 추이, 이른 날부터 (03_movies) */
    public List<TrendRow> findByMovie(Connection conn, String movieCd) throws SQLException {
        List<TrendRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(BY_MOVIE)) {
            ps.setString(1, movieCd);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TrendRow row = new TrendRow();
                    row.setDay(rs.getObject("target_dt", LocalDate.class));
                    row.setRank(rs.getInt("rank_no"));
                    row.setAudiCnt(rs.getInt("audi_cnt"));
                    row.setAudiAcc(rs.getInt("audi_acc"));
                    row.setScrnCnt(rs.getInt("scrn_cnt"));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    /** 관객 기준을 최근에 넘은 영화 코드, 최근 것부터 (06_compare) */
    public List<String> findRecentPassed(Connection conn, int limit) throws SQLException {
        List<String> codes = new ArrayList<>();
        // 전날 줄이 있고 그 사이에 기준을 넘은 줄 (BR-09). 기준은 Milestone.LEVELS의 정수라 입력이 들어가지 않는다
        StringBuilder passed = new StringBuilder();
        for (int level : Milestone.LEVELS) {
            passed.append(passed.length() == 0 ? "" : " OR ").append("(p.audi_acc < ").append(level).append(" AND d.audi_acc >= ").append(level).append(")");
        }
        String sql = "SELECT d.movie_cd, MAX(d.target_dt) AS last_dt FROM daily_box_offices d "
                + "JOIN daily_box_offices p ON p.movie_cd = d.movie_cd AND p.target_dt = DATE_SUB(d.target_dt, INTERVAL 1 DAY) "
                + "WHERE " + passed + " GROUP BY d.movie_cd ORDER BY last_dt DESC, d.movie_cd LIMIT ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    codes.add(rs.getString(1));
                }
            }
        }
        return codes;
    }

    private LocalDate day(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getObject(1, LocalDate.class);
        }
    }

    public CollectStatus getStatus(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(STATUS); ResultSet rs = ps.executeQuery()) {
            rs.next();
            CollectStatus status = new CollectStatus();
            status.setDays(rs.getInt(1));
            status.setFirstDt(rs.getObject(2, LocalDate.class));
            status.setLastDt(rs.getObject(3, LocalDate.class));
            status.setMovies(rs.getInt(4));
            status.setNoDetailMovies(rs.getInt(5));
            return status;
        }
    }
}
