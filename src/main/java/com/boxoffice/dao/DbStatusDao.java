package com.boxoffice.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.boxoffice.dto.DbStatus;
import com.boxoffice.dto.TableInfo;
import com.boxoffice.util.DBUtil;

/**
 * DB 연결 상태를 읽는 DAO (0-5).
 *
 * 데이터를 쓰지 않고 읽기만 한다. 연결 하나로 SQL 두 개를 실행하고,
 * 실패하면 SQLException을 그대로 던진다 — 화면에 무엇을 보여 줄지는 Servlet이 정한다.
 * 상태(필드)가 없어서 Servlet 하나가 여러 요청에서 같이 써도 안전하다.
 */
public class DbStatusDao {

    private static final String STATUS_SQL =
            "SELECT DATABASE(), VERSION(), DATE_FORMAT(NOW(), '%Y-%m-%d %H:%i:%s')";

    private static final String TABLES_SQL =
            "SELECT TABLE_NAME, TABLE_COMMENT FROM information_schema.TABLES "
            + "WHERE TABLE_SCHEMA = DATABASE() ORDER BY TABLE_NAME";

    public DbStatus getStatus() throws SQLException {
        DbStatus status = new DbStatus();

        // 연결·문장·결과를 try-with-resources로 — 예외가 나도 거꾸로 닫힌다
        try (Connection conn = DBUtil.getConnection()) {

            try (PreparedStatement ps = conn.prepareStatement(STATUS_SQL);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    status.setDatabaseName(rs.getString(1));
                    status.setVersion(rs.getString(2));
                    status.setDbTime(rs.getString(3));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(TABLES_SQL);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    status.getTables().add(new TableInfo(rs.getString(1), rs.getString(2)));
                }
            }
        }

        return status;
    }
}
