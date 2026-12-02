package com.boxoffice.dto;

/** members 한 줄 (04_member). 비밀번호 해시가 들어 있으므로 화면·세션으로 내보내지 않는다 — 그때는 LoginMember */
public class Member {

    private int memberId;
    private String loginId;
    private String passwordHash;  // jBCrypt 60자. 원문은 어디에도 두지 않는다
    private String nickname;
    private String role;  // USER · ADMIN

    public int getMemberId() {
        return memberId;
    }

    public void setMemberId(int memberId) {
        this.memberId = memberId;
    }

    public String getLoginId() {
        return loginId;
    }

    public void setLoginId(String loginId) {
        this.loginId = loginId;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
