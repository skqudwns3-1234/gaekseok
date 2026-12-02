package com.boxoffice.dto;

import java.io.Serializable;

/** 로그인한 회원 — 세션에 담는 값은 이 네 가지뿐이다 (04_member, L2). 세션 속성 이름은 loginMember (P082) */
public class LoginMember implements Serializable {

    public static final String SESSION_KEY = "loginMember";
    private static final long serialVersionUID = 1L;

    private final int memberId;
    private final String loginId;
    private final String nickname;
    private final String role;

    public LoginMember(int memberId, String loginId, String nickname, String role) {
        this.memberId = memberId;
        this.loginId = loginId;
        this.nickname = nickname;
        this.role = role;
    }

    /** DB의 CHECK는 소문자 admin도 통과시키므로 대소문자까지 정확히 본다 (B18) */
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public int getMemberId() {
        return memberId;
    }

    public String getLoginId() {
        return loginId;
    }

    public String getNickname() {
        return nickname;
    }

    public String getRole() {
        return role;
    }
}
