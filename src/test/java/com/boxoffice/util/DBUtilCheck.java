package com.boxoffice.util;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * DBUtil 연결 확인 (0-3). Eclipse에서 Run As → Java Application.
 * 데이터를 쓰거나 지우지 않고 읽기만 한다. 0-5 Servlet이 생기기 전에 연결 층만 따로 검증한다.
 *
 * [1] SELECT 1  [2] 한글·이모지 주고받기  [3] 표 9개와 COMMENT 한글
 * [4] 날짜(DB 오늘 = Java 오늘, LocalDate 왕복)  [5] 연결 문자셋·시간대
 */
public class DBUtilCheck {

    private static int failures = 0;

    public static void main(String[] args) {
        System.out.println("== DBUtil 연결 확인 ==");
        long start = System.nanoTime();

        try (Connection conn = DBUtil.getConnection()) {
            System.out.println("연결 성공 (" + elapsedMs(start) + "ms)");

            // [1] SELECT 1
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT 1")) {
                rs.next();
                check("[1] SELECT 1", rs.getInt(1) == 1, String.valueOf(rs.getInt(1)));
            }

            // [2] 한글·이모지를 보냈다가 그대로 돌아오는지 (utf8mb4)
            String sent = "객석 🎬 한글 확인";
            try (PreparedStatement ps = conn.prepareStatement("SELECT ?")) {
                ps.setString(1, sent);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    String got = rs.getString(1);
                    check("[2] 한글·이모지 주고받기", sent.equals(got), got);
                }
            }

            // [3] 지금 DB의 표 개수와 COMMENT(001_init.sql에 한글로 적은 설명)
            String tableSql = "SELECT TABLE_NAME, TABLE_COMMENT FROM information_schema.TABLES "
                    + "WHERE TABLE_SCHEMA = DATABASE() ORDER BY TABLE_NAME";
            int tables = 0;
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(tableSql)) {
                while (rs.next()) {
                    tables++;
                    System.out.println("      " + rs.getString(1) + " — " + rs.getString(2));
                }
            }
            check("[3] 표 개수 9", tables == 9, String.valueOf(tables));

            // [4] 날짜: DB의 오늘과 Java의 오늘(Asia/Seoul)이 같은지, LocalDate가 하루 밀리지 않고 왕복하는지
            LocalDate javaToday = LocalDate.now(ZoneId.of("Asia/Seoul"));
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT CURDATE()")) {
                rs.next();
                LocalDate dbToday = rs.getObject(1, LocalDate.class);
                check("[4] DB 오늘 = Java 오늘", javaToday.equals(dbToday), "DB " + dbToday + " / Java " + javaToday);
            }
            LocalDate sentDate = LocalDate.of(2025, 1, 1);
            try (PreparedStatement ps = conn.prepareStatement("SELECT CAST(? AS DATE)")) {
                ps.setObject(1, sentDate);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    LocalDate gotDate = rs.getObject(1, LocalDate.class);
                    check("[4] 날짜 왕복", sentDate.equals(gotDate), sentDate + " → " + gotDate);
                }
            }

            // [5] 연결 문자셋·정렬 규칙·시간대 (참고용 표시)
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT @@character_set_connection, @@collation_connection, @@session.time_zone, NOW()")) {
                rs.next();
                check("[5] 연결 문자셋 utf8mb4", "utf8mb4".equals(rs.getString(1)),
                        rs.getString(1) + " / " + rs.getString(2) + " / time_zone " + rs.getString(3)
                                + " / NOW " + rs.getString(4));
            }

        } catch (SQLException e) {
            System.out.println("연결 실패 (" + elapsedMs(start) + "ms)");
            System.out.println(e.getMessage());
            System.out.println("SQLState=" + e.getSQLState() + ", 오류 번호=" + e.getErrorCode());
            System.exit(1);
        }

        System.out.println(failures == 0 ? "결과: 모두 통과" : "결과: 다른 항목 " + failures + "개");
        System.exit(failures == 0 ? 0 : 2);
    }

    private static void check(String name, boolean ok, String detail) {
        if (!ok) {
            failures++;
        }
        System.out.println((ok ? "  같음 " : "  다름 ") + name + " : " + detail);
    }

    private static long elapsedMs(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }
}
