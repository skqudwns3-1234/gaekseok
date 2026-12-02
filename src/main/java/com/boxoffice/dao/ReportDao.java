package com.boxoffice.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 취향 리포트 재료 (08_report). 모두 읽기만 한다. 내 것은 늘 회원 조건으로 (BR-14) */
public class ReportDao {

    /** 영화마다 마지막 관람의 평점 (RQ13) — 더 늦은 기록이 없는 줄만 */
    private static final String LAST_RATINGS =
            "SELECT r.movie_cd, r.rating FROM watch_records r WHERE r.member_id = ? AND NOT EXISTS ("
            + "SELECT 1 FROM watch_records n WHERE n.member_id = r.member_id AND n.movie_cd = r.movie_cd "
            + "AND (n.watched_on > r.watched_on OR (n.watched_on = r.watched_on AND n.record_id > r.record_id))) ORDER BY r.movie_cd";
    private static final String SUMMARY =
            "SELECT COUNT(*) AS records, MIN(watched_on) AS first_day, MAX(watched_on) AS last_day FROM watch_records WHERE member_id = ?";
    private static final String MY_MOVIES = "(SELECT movie_cd FROM watch_records WHERE member_id = ?)";
    private static final String GENRES = "SELECT movie_cd, genre_nm FROM movie_genres WHERE movie_cd IN " + MY_MOVIES + " ORDER BY movie_cd, seq";
    private static final String NATIONS = "SELECT movie_cd, nation_nm FROM movie_nations WHERE movie_cd IN " + MY_MOVIES + " ORDER BY movie_cd, seq";
    private static final String DIRECTORS = "SELECT movie_cd, director_nm FROM movie_directors WHERE movie_cd IN " + MY_MOVIES + " ORDER BY movie_cd, director_nm";
    /** 대중 장르 — 관객을 그 영화의 장르 수로 나눠 장르별로 더한다. 장르 없는 영화는 빈 글자(미상) (BR-10) */
    private static final String PUBLIC_GENRES =
            "SELECT IFNULL(g.genre_nm, '') AS genre, SUM(d.audi_cnt / IFNULL(c.n, 1)) AS audience "
            + "FROM daily_box_offices d LEFT JOIN movie_genres g ON g.movie_cd = d.movie_cd "
            + "LEFT JOIN (SELECT movie_cd, COUNT(*) AS n FROM movie_genres GROUP BY movie_cd) c ON c.movie_cd = d.movie_cd "
            + "WHERE d.target_dt BETWEEN ? AND ? GROUP BY IFNULL(g.genre_nm, '')";

    /** 영화 코드 → 마지막 평점 */
    public Map<String, BigDecimal> findLastRatings(Connection conn, int memberId) throws SQLException {
        Map<String, BigDecimal> ratings = new LinkedHashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(LAST_RATINGS)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ratings.put(rs.getString("movie_cd"), rs.getBigDecimal("rating"));
                }
            }
        }
        return ratings;
    }

    /** [기록 수, 첫 관람일, 마지막 관람일] — 기록이 없으면 날짜는 null */
    public Object[] findSummary(Connection conn, int memberId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SUMMARY)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Object[] {rs.getInt("records"), rs.getObject("first_day", LocalDate.class), rs.getObject("last_day", LocalDate.class)};
            }
        }
    }

    public Map<String, List<String>> findGenres(Connection conn, int memberId) throws SQLException {
        return findMine(conn, memberId, GENRES);
    }

    public Map<String, List<String>> findNations(Connection conn, int memberId) throws SQLException {
        return findMine(conn, memberId, NATIONS);
    }

    public Map<String, List<String>> findDirectors(Connection conn, int memberId) throws SQLException {
        return findMine(conn, memberId, DIRECTORS);
    }

    /** 내가 본 영화의 장르·국가·감독 — 영화 코드 → 값 목록 */
    private Map<String, List<String>> findMine(Connection conn, int memberId, String sql) throws SQLException {
        Map<String, List<String>> values = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    values.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(rs.getString(2));
                }
            }
        }
        return values;
    }

    /** 장르 → 대중 관객(장르 수로 나눈 값). 장르 없는 영화는 키가 빈 글자 */
    public Map<String, Double> findPublicGenres(Connection conn, LocalDate from, LocalDate to) throws SQLException {
        Map<String, Double> audience = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(PUBLIC_GENRES)) {
            ps.setObject(1, from);
            ps.setObject(2, to);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    audience.put(rs.getString("genre"), rs.getDouble("audience"));
                }
            }
        }
        return audience;
    }
}
