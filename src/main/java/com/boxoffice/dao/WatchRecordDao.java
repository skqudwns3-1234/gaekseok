package com.boxoffice.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.MyMovie;
import com.boxoffice.dto.WatchPage;
import com.boxoffice.dto.WatchRecord;
import com.boxoffice.dto.WatchRow;

/**
 * watch_records (05_watch-wish). 연결은 서비스에서 받는다.
 * 한 건을 읽고 고치고 지우는 SQL에는 모두 회원 조건이 있다 — 남의 번호를 넣으면 0줄이다 (BR-14).
 */
public class WatchRecordDao {

    private static final String SAME_DAY =
            "SELECT COUNT(*) FROM watch_records WHERE member_id = ? AND movie_cd = ? AND watched_on = ? AND record_id <> ?";
    private static final String INSERT =
            "INSERT INTO watch_records (member_id, movie_cd, watched_on, rating, review) VALUES (?, ?, ?, ?, ?)";
    // 영화는 바꾸지 않는다 (BR-12)
    private static final String UPDATE =
            "UPDATE watch_records SET watched_on = ?, rating = ?, review = ? WHERE record_id = ? AND member_id = ?";
    private static final String DELETE = "DELETE FROM watch_records WHERE record_id = ? AND member_id = ?";
    private static final String FIND_MINE =
            "SELECT r.record_id, r.member_id, r.movie_cd, r.watched_on, r.rating, r.review, m.movie_nm, m.open_dt "
            + "FROM watch_records r JOIN movies m ON m.movie_cd = r.movie_cd WHERE r.record_id = ? AND r.member_id = ?";
    private static final String COUNT =
            "SELECT COUNT(*) AS total, COUNT(DISTINCT movie_cd) AS movies FROM watch_records WHERE member_id = ?";
    // has_day — stored는 MySQL 예약어라 이름으로 못 쓴다
    private static final String LIST =
            "SELECT r.record_id, r.movie_cd, r.watched_on, r.rating, r.review, m.movie_nm, m.open_dt, d.rank_no, "
            + "EXISTS (SELECT 1 FROM daily_box_offices x WHERE x.target_dt = r.watched_on) AS has_day "
            + "FROM watch_records r JOIN movies m ON m.movie_cd = r.movie_cd "
            + "LEFT JOIN daily_box_offices d ON d.movie_cd = r.movie_cd AND d.target_dt = r.watched_on "
            + "WHERE r.member_id = ? ORDER BY r.watched_on DESC, r.record_id DESC LIMIT ? OFFSET ?";
    private static final String COUNT_OF_MOVIE = "SELECT COUNT(*) FROM watch_records WHERE member_id = ? AND movie_cd = ?";
    private static final String LAST_OF_MOVIE =
            "SELECT watched_on, rating FROM watch_records WHERE member_id = ? AND movie_cd = ? "
            + "ORDER BY watched_on DESC, record_id DESC LIMIT 1";

    /** 그날 그 영화의 기록이 이미 있는가. 수정할 때는 자기 번호(exceptId)를 뺀다 */
    public boolean existsSameDay(Connection conn, int memberId, String movieCd, LocalDate day, int exceptId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SAME_DAY)) {
            ps.setInt(1, memberId);
            ps.setString(2, movieCd);
            ps.setObject(3, day);
            ps.setInt(4, exceptId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    public void insert(Connection conn, WatchRecord r) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setInt(1, r.getMemberId());
            ps.setString(2, r.getMovieCd());
            ps.setObject(3, r.getWatchedOn());
            ps.setBigDecimal(4, r.getRating());
            ps.setString(5, r.getReview());
            ps.executeUpdate();
        }
    }

    /** @return 고친 줄 수. 없거나 남의 것이면 0 */
    public int update(Connection conn, WatchRecord r) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setObject(1, r.getWatchedOn());
            ps.setBigDecimal(2, r.getRating());
            ps.setString(3, r.getReview());
            ps.setInt(4, r.getRecordId());
            ps.setInt(5, r.getMemberId());
            return ps.executeUpdate();
        }
    }

    /** @return 지운 줄 수. 없거나 남의 것이면 0 */
    public int delete(Connection conn, int memberId, int recordId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setInt(1, recordId);
            ps.setInt(2, memberId);
            return ps.executeUpdate();
        }
    }

    /** 없거나 남의 것이면 null */
    public WatchRecord findMine(Connection conn, int memberId, int recordId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(FIND_MINE)) {
            ps.setInt(1, recordId);
            ps.setInt(2, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                WatchRecord r = new WatchRecord();
                r.setRecordId(rs.getInt("record_id"));
                r.setMemberId(rs.getInt("member_id"));
                r.setMovieCd(rs.getString("movie_cd"));
                r.setWatchedOn(rs.getObject("watched_on", LocalDate.class));
                r.setRating(rs.getBigDecimal("rating"));
                r.setReview(rs.getString("review"));
                r.setMovieNm(rs.getString("movie_nm"));
                r.setOpenDt(rs.getObject("open_dt", LocalDate.class));
                return r;
            }
        }
    }

    /** 기록 수와 서로 다른 영화 수를 page에 담는다 */
    public void count(Connection conn, int memberId, WatchPage page) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(COUNT)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                page.setTotal(rs.getInt("total"));
                page.setMovies(rs.getInt("movies"));
            }
        }
    }

    /** 관람일 최신순. 같은 날이면 나중에 적은 것이 먼저 (Y5) */
    public List<WatchRow> findAll(Connection conn, int memberId, int limit, int offset) throws SQLException {
        List<WatchRow> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(LIST)) {
            ps.setInt(1, memberId);
            ps.setInt(2, limit);
            ps.setInt(3, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    WatchRow row = new WatchRow();
                    row.setRecordId(rs.getInt("record_id"));
                    row.setMovieCd(rs.getString("movie_cd"));
                    row.setMovieNm(rs.getString("movie_nm"));
                    row.setOpenDt(rs.getObject("open_dt", LocalDate.class));
                    row.setWatchedOn(rs.getObject("watched_on", LocalDate.class));
                    row.setRating(rs.getBigDecimal("rating"));
                    row.setReview(rs.getString("review"));
                    row.setRank(rs.getObject("rank_no", Integer.class));
                    row.setStored(rs.getBoolean("has_day"));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    /** 그 영화의 내 기록 수와 마지막 관람을 my에 담는다 */
    public void fillMine(Connection conn, int memberId, String movieCd, MyMovie my) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(COUNT_OF_MOVIE)) {
            ps.setInt(1, memberId);
            ps.setString(2, movieCd);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                my.setCount(rs.getInt(1));
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(LAST_OF_MOVIE)) {
            ps.setInt(1, memberId);
            ps.setString(2, movieCd);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    my.setLastDay(rs.getObject("watched_on", LocalDate.class));
                    my.setLastRating(rs.getBigDecimal("rating"));
                }
            }
        }
    }
}
