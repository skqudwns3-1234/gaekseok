package com.boxoffice.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import com.boxoffice.dto.Member;

/** members (04_member). 연결은 서비스에서 받는다 */
public class MemberDao {

    private static final String BY_LOGIN_ID =
            "SELECT member_id, login_id, password_hash, nickname, role FROM members WHERE login_id = ?";

    private static final String LOCK = "SELECT member_id FROM members WHERE member_id = ? FOR UPDATE";

    // role은 적지 않는다 — 가입은 늘 DB 기본값 USER (BR-15)
    private static final String INSERT = "INSERT INTO members (login_id, password_hash, nickname) VALUES (?, ?, ?)";

    /** 회원 줄을 트랜잭션이 끝날 때까지 잠근다 — 같은 회원의 저장은 한 번에 하나씩 (05 Y6). 회원이 없으면 false */
    public boolean lock(Connection conn, int memberId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(LOCK)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** 없으면 null. DB는 대소문자를 구분하지 않으므로 같은 글자인지는 서비스가 다시 본다 */
    public Member findByLoginId(Connection conn, String loginId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(BY_LOGIN_ID)) {
            ps.setString(1, loginId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Member m = new Member();
                m.setMemberId(rs.getInt("member_id"));
                m.setLoginId(rs.getString("login_id"));
                m.setPasswordHash(rs.getString("password_hash"));
                m.setNickname(rs.getString("nickname"));
                m.setRole(rs.getString("role"));
                return m;
            }
        }
    }

    /** @return 새 회원 번호. 아이디가 이미 있으면 SQLException (오류 번호 1062) */
    public int insert(Connection conn, Member member) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, member.getLoginId());
            ps.setString(2, member.getPasswordHash());
            ps.setString(3, member.getNickname());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
