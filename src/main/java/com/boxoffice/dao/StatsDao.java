package com.boxoffice.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.LongRunRow;
import com.boxoffice.dto.MonthRow;

/** 통계 (09_stats). 모두 읽기만 한다. 장르 합계는 ReportDao.findPublicGenres를 같이 쓴다 */
public class StatsDao {

    private static final String MONTHS =
            "SELECT DATE_FORMAT(target_dt, '%Y-%m') AS ym, COUNT(DISTINCT target_dt) AS days, SUM(audi_cnt) AS audience, "
            + "MIN(target_dt) AS first_day, MAX(target_dt) AS last_day FROM daily_box_offices GROUP BY DATE_FORMAT(target_dt, '%Y-%m') ORDER BY ym";
    /** 같은 일수면 누적 관객이 많은 순 → 제목 → 코드 (V7) */
    private static final String LONG_RUN =
            "SELECT d.movie_cd, m.movie_nm, m.open_dt, COUNT(*) AS days, MIN(d.target_dt) AS first_day, MAX(d.target_dt) AS last_day, "
            + "MAX(d.audi_acc) AS acc, (SELECT MIN(x.target_dt) FROM daily_box_offices x WHERE x.movie_cd = d.movie_cd) AS first_top "
            + "FROM daily_box_offices d JOIN movies m ON m.movie_cd = d.movie_cd WHERE d.target_dt BETWEEN ? AND ? "
            + "GROUP BY d.movie_cd, m.movie_nm, m.open_dt ORDER BY days DESC, acc DESC, m.movie_nm, d.movie_cd LIMIT ?";

    public List<MonthRow> findMonths(Connection conn) throws SQLException {
        List<MonthRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(MONTHS); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MonthRow row = new MonthRow();
                row.setMonth(YearMonth.parse(rs.getString("ym")));
                row.setDays(rs.getInt("days"));
                row.setAudience(rs.getLong("audience"));
                row.setFirstDay(rs.getObject("first_day", LocalDate.class));
                row.setLastDay(rs.getObject("last_day", LocalDate.class));
                rows.add(row);
            }
        }
        return rows;
    }

    public List<LongRunRow> findLongRuns(Connection conn, LocalDate from, LocalDate to, int limit) throws SQLException {
        List<LongRunRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(LONG_RUN)) {
            ps.setObject(1, from);
            ps.setObject(2, to);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LongRunRow row = new LongRunRow();
                    row.setMovieCd(rs.getString("movie_cd"));
                    row.setMovieNm(rs.getString("movie_nm"));
                    row.setOpenDt(rs.getObject("open_dt", LocalDate.class));
                    row.setDays(rs.getInt("days"));
                    row.setFirstDay(rs.getObject("first_day", LocalDate.class));
                    row.setLastDay(rs.getObject("last_day", LocalDate.class));
                    row.setAudiAcc(rs.getInt("acc"));
                    row.setFirstTopDay(rs.getObject("first_top", LocalDate.class));
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}
