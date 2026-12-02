package com.boxoffice.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.WishRow;

/** wishes (05_watch-wish). (회원, 영화)가 키라 한 영화를 두 번 담을 수 없다 */
public class WishDao {

    private static final String INSERT = "INSERT INTO wishes (member_id, movie_cd) VALUES (?, ?)";
    private static final String DELETE = "DELETE FROM wishes WHERE member_id = ? AND movie_cd = ?";
    private static final String EXISTS = "SELECT COUNT(*) FROM wishes WHERE member_id = ? AND movie_cd = ?";
    // 기준일(latest)은 한 번만 구하고, 영화마다 기준일·7일 전·마지막 10위 날의 값을 하위 질의로 읽는다 (07)
    private static final String LIST =
            "SELECT w.movie_cd, m.movie_nm, m.open_dt, MAX(d.audi_acc) AS acc, MAX(d.target_dt) AS last_top, b.latest, "
            + "(SELECT n.rank_no FROM daily_box_offices n WHERE n.movie_cd = w.movie_cd AND n.target_dt = b.latest) AS now_rank, "
            + "(SELECT n.scrn_cnt FROM daily_box_offices n WHERE n.movie_cd = w.movie_cd AND n.target_dt = b.latest) AS now_scrn, "
            + "(SELECT p.scrn_cnt FROM daily_box_offices p WHERE p.movie_cd = w.movie_cd "
            + "AND p.target_dt = b.latest - INTERVAL 7 DAY) AS prev_scrn, "
            + "(SELECT r.rank_no FROM daily_box_offices r WHERE r.movie_cd = w.movie_cd ORDER BY r.target_dt DESC LIMIT 1) AS last_rank, "
            + "(SELECT COUNT(DISTINCT x.target_dt) FROM daily_box_offices x WHERE x.target_dt > "
            + "(SELECT MAX(y.target_dt) FROM daily_box_offices y WHERE y.movie_cd = w.movie_cd)) AS out_days "
            + "FROM wishes w JOIN movies m ON m.movie_cd = w.movie_cd "
            + "LEFT JOIN daily_box_offices d ON d.movie_cd = w.movie_cd "
            + "CROSS JOIN (SELECT MAX(target_dt) AS latest FROM daily_box_offices) b "
            + "WHERE w.member_id = ? GROUP BY w.movie_cd, m.movie_nm, m.open_dt, w.created_at, b.latest "
            + "ORDER BY w.created_at DESC, w.movie_cd DESC";

    public void insert(Connection conn, int memberId, String movieCd) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setInt(1, memberId);
            ps.setString(2, movieCd);
            ps.executeUpdate();
        }
    }

    /** @return 지운 줄 수. 담지 않았으면 0 */
    public int delete(Connection conn, int memberId, String movieCd) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setInt(1, memberId);
            ps.setString(2, movieCd);
            return ps.executeUpdate();
        }
    }

    public boolean exists(Connection conn, int memberId, String movieCd) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(EXISTS)) {
            ps.setInt(1, memberId);
            ps.setString(2, movieCd);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /** 최근에 담은 순. 종료 임박 판단 재료도 같이 (07) */
    public List<WishRow> findAll(Connection conn, int memberId) throws SQLException {
        List<WishRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(LIST)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    WishRow row = new WishRow();
                    row.setMovieCd(rs.getString("movie_cd"));
                    row.setMovieNm(rs.getString("movie_nm"));
                    row.setOpenDt(rs.getObject("open_dt", LocalDate.class));
                    row.setAudiAcc(rs.getInt("acc"));
                    row.setLastTopDay(rs.getObject("last_top", LocalDate.class));
                    row.setNowRank(rs.getObject("now_rank", Integer.class));
                    row.setNowScreens(rs.getObject("now_scrn", Integer.class));
                    row.setPrevScreens(rs.getObject("prev_scrn", Integer.class));
                    row.setLastRank(rs.getObject("last_rank", Integer.class));
                    row.setOutDays(rs.getInt("out_days"));
                    row.setBasis(rs.getObject("latest", LocalDate.class));
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}
