	package com.boxoffice.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * MySQL 연결을 만들어 주는 도구 (0-3).
 *
 * - 연결 정보는 src/main/resources/db.properties(Git 제외)에서 클래스가 처음 쓰일 때 한 번 읽어 기억한다.
 * - DAO는 try (Connection conn = DBUtil.getConnection(); ...) 로 받아 쓰고, 블록이 끝나면 자동으로 닫힌다.
 * - 실패하면 SQLException을 던지고, 메시지 앞머리 [ ... ]로 원인을 구분한다. 비밀번호는 어떤 메시지에도 넣지 않는다.
 */
public class DBUtil {

    private static final String CONFIG_FILE = "db.properties";
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";

    private static String url;
    private static String user;
    private static String password;

    /** 설정을 읽다가 생긴 문제. null이면 정상. static 블록에서 예외를 던지지 않고 여기 기억해 둔다 */
    private static final String setupError;

    static {
        setupError = init();
    }

    private DBUtil() {
        // 객체를 만들지 않고 DBUtil.getConnection()으로만 쓴다
    }

    /** 설정 파일 읽기 + 드라이버 올리기. 문제가 있으면 원인 문장을, 없으면 null을 돌려준다 */
    private static String init() {
        Properties props = new Properties();

        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in == null) {
                return "[DB 설정 파일 없음] src/main/resources/db.properties 가 없습니다. "
                        + "db.properties.example 을 복사해 만든 뒤 Tomcat을 다시 시작하세요";
            }
            // UTF-8로 읽는다 (기본 load(InputStream)은 ISO-8859-1이라 한글이 깨짐).
            // 메모장 등이 파일 맨 앞에 붙이는 BOM(﻿)은 첫 키 이름을 망가뜨리므로 떼어 낸다
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            if (text.startsWith("﻿")) {
                text = text.substring(1);
            }
            props.load(new StringReader(text));
        } catch (IOException e) {
            return "[DB 설정 파일 읽기 실패] " + e.getMessage();
        }

        url = trimmed(props, "db.url");
        user = trimmed(props, "db.user");
        password = trimmed(props, "db.password");

        if (url == null || url.isEmpty()) {
            return missing("db.url");
        }
        if (user == null || user.isEmpty()) {
            return missing("db.user");
        }
        if (password == null) {
            // 키 자체가 없을 때만. 빈 값은 허용하고, 로그인 실패 메시지에서 알려 준다
            return missing("db.password");
        }

        try {
            Class.forName(DRIVER);
        } catch (ClassNotFoundException e) {
            return "[DB 드라이버 없음] " + DRIVER + " 를 찾을 수 없습니다. pom.xml의 mysql-connector-j 를 확인하세요";
        }
        return null;
    }

    /** 값의 앞뒤 공백을 지운다 (Properties는 값 끝의 공백을 그대로 두어서 "root "가 다른 사용자가 됨) */
    private static String trimmed(Properties props, String key) {
        String value = props.getProperty(key);
        return value == null ? null : value.trim();
    }

    private static String missing(String key) {
        return "[DB 설정 값 없음] db.properties 의 " + key + " 가 없거나 비어 있습니다. "
                + "고친 뒤 Tomcat을 다시 시작하세요";
    }

    /**
     * 새 연결을 하나 만들어 돌려준다. 닫는 것은 받은 쪽(DAO)이 try-with-resources로 한다.
     *
     * @throws SQLException 메시지 앞머리로 원인 구분 —
     *         [DB 설정 파일 없음] [DB 설정 파일 읽기 실패] [DB 설정 값 없음] [DB 드라이버 없음]
     *         [DB 로그인 실패] [DB 없음] [DB 연결 불가] [DB 오류]
     */
    public static Connection getConnection() throws SQLException {
        if (setupError != null) {
            throw new SQLException(setupError);
        }
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            // 원래 예외(e)와 SQLState·MySQL 오류 번호는 그대로 두고, 앞머리만 붙여 다시 던진다
            throw new SQLException(describe(e), e.getSQLState(), e.getErrorCode(), e);
        }
    }

    /** MySQL 오류 번호·SQLState로 원인을 나눈다 */
    private static String describe(SQLException e) {
        int code = e.getErrorCode();
        String state = e.getSQLState();
        String original = firstLine(e.getMessage());

        if (code == 1045) {
            String hint = password.isEmpty() ? " (db.password 가 비어 있음)" : "";
            return "[DB 로그인 실패] db.user·db.password 를 확인하세요" + hint + " — " + original;
        }
        if (code == 1049) {
            return "[DB 없음] db.url 의 DB 이름을 확인하세요 (db/001_init.sql 을 실행했는지) — " + original;
        }
        if (state != null && state.startsWith("08")) {
            return "[DB 연결 불가] MySQL이 켜져 있는지, db.url 의 호스트·포트를 확인하세요 — " + original;
        }
        return "[DB 오류] " + original;
    }

    /** 드라이버 메시지는 여러 줄로 길어서 첫 줄만 쓴다 */
    private static String firstLine(String message) {
        if (message == null) {
            return "";
        }
        int newline = message.indexOf('\n');
        return newline < 0 ? message : message.substring(0, newline).trim();
    }
}
