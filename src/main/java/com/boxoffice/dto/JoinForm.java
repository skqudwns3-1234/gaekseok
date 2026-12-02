package com.boxoffice.dto;

/** 가입 입력값과 칸별 안내 (04_member). 비밀번호는 담지 않는다 — 오류 때 칸을 비워야 한다 (EX-16) */
public class JoinForm {

    private String loginId = "";
    private String nickname = "";
    private String loginIdError;
    private String passwordError;
    private String password2Error;
    private String nicknameError;

    public boolean isValid() {
        return loginIdError == null && passwordError == null && password2Error == null && nicknameError == null;
    }

    public String getLoginId() {
        return loginId;
    }

    public void setLoginId(String loginId) {
        this.loginId = loginId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getLoginIdError() {
        return loginIdError;
    }

    public void setLoginIdError(String loginIdError) {
        this.loginIdError = loginIdError;
    }

    public String getPasswordError() {
        return passwordError;
    }

    public void setPasswordError(String passwordError) {
        this.passwordError = passwordError;
    }

    public String getPassword2Error() {
        return password2Error;
    }

    public void setPassword2Error(String password2Error) {
        this.password2Error = password2Error;
    }

    public String getNicknameError() {
        return nicknameError;
    }

    public void setNicknameError(String nicknameError) {
        this.nicknameError = nicknameError;
    }
}
