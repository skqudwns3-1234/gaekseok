package com.boxoffice.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.boxoffice.dto.CollectLog;

/** collect_logs (01_collect). 수집이 끝날 때 한 줄 넣고, 화면에는 최근 것부터 보여 준다 */
public class CollectLogDao {

    private static final String INSERT =
            "INSERT INTO collect_logs (trigger_type, from_dt, to_dt, started_at, finished_at, "
            + "saved_days, skipped_days, failed_days, new_movies, message) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String RECENT =
            "SELECT log_id, trigger_type, from_dt, to_dt, started_at, finished_at, "
            + "saved_days, skipped_days, failed_days, new_movies, message FROM collect_logs ORDER BY log_id DESC LIMIT ?";

    public void insert(Connection conn, CollectLog log) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, log.getTriggerType());
            ps.setObject(2, log.getFromDt());
            ps.setObject(3, log.getToDt());
            ps.setObject(4, log.getStartedAt());
            ps.setObject(5, log.getFinishedAt());
            ps.setInt(6, log.getSavedDays());
            ps.setInt(7, log.getSkippedDays());
            ps.setInt(8, log.getFailedDays());
            ps.setInt(9, log.getNewMovies());
            ps.setString(10, log.getMessage());
            ps.executeUpdate();
        }
    }

    public List<CollectLog> findRecent(Connection conn, int limit) throws SQLException {
        List<CollectLog> logs = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(RECENT)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CollectLog log = new CollectLog();
                    log.setLogId(rs.getInt(1));
                    log.setTriggerType(rs.getString(2));
                    log.setFromDt(rs.getObject(3, LocalDate.class));
                    log.setToDt(rs.getObject(4, LocalDate.class));
                    log.setStartedAt(rs.getObject(5, LocalDateTime.class));
                    log.setFinishedAt(rs.getObject(6, LocalDateTime.class));
                    log.setSavedDays(rs.getInt(7));
                    log.setSkippedDays(rs.getInt(8));
                    log.setFailedDays(rs.getInt(9));
                    log.setNewMovies(rs.getInt(10));
                    log.setMessage(rs.getString(11));
                    logs.add(log);
                }
            }
        }
        return logs;
    }
}
