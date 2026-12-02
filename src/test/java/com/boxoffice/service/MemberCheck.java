package com.boxoffice.service;

import org.mindrot.jbcrypt.BCrypt;

import com.boxoffice.dto.JoinForm;
import com.boxoffice.dto.LoginMember;
import com.boxoffice.dto.Member;

/**
 * 회원 규칙 확인 (04_member). Eclipse에서 Run As → Java Application.
 * DB를 쓰지 않으므로 몇 번이든 다시 돌릴 수 있다. 여기의 비밀번호는 시험용 글자일 뿐 실제 회원의 것이 아니다.
 */
public class MemberCheck {

    private static int failures = 0;

    public static void main(String[] args) {
        loginId();
        password();
        nickname();
        login();
        System.out.println(failures == 0 ? "== 모두 통과 ==" : "== 실패 " + failures + "개 ==");
    }

    private static void loginId() {
        id("B1 없음", null, false);
        id("B1 빈 값", "", false);
        id("B1 공백만", "   ", false);
        id("B2 3자", "abc", false);
        id("B2 4자", "abc1", true);
        id("B2 20자", "a".repeat(20), true);
        id("B2 21자", "a".repeat(21), false);
        id("B2 대문자", "Abcd", false);
        id("B2 한글", "가나다라", false);
        id("B2 가운데 공백", "ab cd", false);
        id("B2 전각 숫자", "abc１２", false);
        id("B2 줄바꿈 끝", "abcd\nx", false);
        id("B2 밑줄", "ab_cd", false);
        id("B2 악센트", "josé", false);
        check("B2 앞뒤 공백은 지움", form(" abcd ", "Abcd123!", "Abcd123!", "닉넴").getLoginId().equals("abcd") && form(" abcd ", "Abcd123!", "Abcd123!", "닉넴").isValid());
    }

    private static void id(String name, String id, boolean ok) {
        check(name, (form(id, "Abcd123!", "Abcd123!", "닉네임").getLoginIdError() == null) == ok);
    }

    private static void password() {
        pw("B3 없음", null, false);
        pw("B3 7자", "Abc123!", false);
        pw("B4 8자", "Abc1234!", true);
        pw("B4 64자", "a".repeat(64), true);
        pw("B3 65자", "a".repeat(65), false);
        pw("B3 한글", "비밀번호비밀번호", false);
        pw("B3 이모지", "abcdefg🎬", false);
        pw("B3 공백", "abcd efgh", false);
        pw("B3 끝 공백", "abcdefgh ", false);
        pw("B3 탭", "abcd\tefgh", false);
        pw("B3 줄바꿈", "abcdefgh\n", false);
        StringBuilder all = new StringBuilder();
        for (char c = '!'; c <= '~'; c++) {
            all.append(c);
        }
        pw("B4 특수문자 앞 절반", all.substring(0, 47), true);
        pw("B4 특수문자 뒤 절반", all.substring(47), true);
        JoinForm f = form("abcd", "Abcd123!", "Abcd123?", "닉네임");
        check("B3 확인이 다름", f.getPasswordError() == null && f.getPassword2Error().contains("달라요"));
        check("B3 확인이 빔", form("abcd", "Abcd123!", "", "닉네임").getPassword2Error() != null && form("abcd", "Abcd123!", null, "닉네임").getPassword2Error() != null);
        check("B1 모두 빔", form(null, null, null, null).getLoginIdError() != null && form(null, null, null, null).getPasswordError() != null && form(null, null, null, null).getNicknameError() != null);
    }

    private static void pw(String name, String pw, boolean ok) {
        check(name, (form("abcd", pw, pw, "닉네임").getPasswordError() == null) == ok);
    }

    private static void nickname() {
        nick("B5 1자", "홍", false);
        nick("B5 2자", "홍길", true);
        nick("B5 10자", "가".repeat(10), true);
        nick("B5 11자", "가".repeat(11), false);
        nick("B5 이모지 10개", "🎬".repeat(10), true);
        nick("B5 이모지 11개", "🎬".repeat(11), false);
        nick("B5 태그", "<b>a</b>", true);
        nick("B5 공백만", "    ", false);
        nick("B5 줄바꿈", "홍\n길동", false);
        nick("B5 글자 방향 뒤집기", "ab\u202Ecd", false);
        nick("B5 안 보이는 글자뿐", "\u200B\u200B\u200B", false);
        nick("B5 전각 공백뿐", "　　", false);
        check("B5 앞뒤 공백은 지움", form("abcd", "Abcd123!", "Abcd123!", "  홍길동 ").getNickname().equals("홍길동"));
        String nfd = java.text.Normalizer.normalize("가나다라마바사아자차", java.text.Normalizer.Form.NFD);
        check("B5 자모로 나뉜 10자", form("abcd", "Abcd123!", "Abcd123!", nfd).getNicknameError() == null);
    }

    private static void nick(String name, String nick, boolean ok) {
        check(name, (form("abcd", "Abcd123!", "Abcd123!", nick).getNicknameError() == null) == ok);
    }

    private static void login() {
        Member m = new Member();
        m.setMemberId(7);
        m.setLoginId("abcd");
        m.setNickname("홍길동");
        m.setRole("USER");
        m.setPasswordHash(BCrypt.hashpw("Abcd123!", BCrypt.gensalt(4)));
        LoginMember ok = MemberService.match(m, "abcd", "Abcd123!");
        check("로그인 됨", ok != null && ok.getMemberId() == 7 && ok.getNickname().equals("홍길동") && !ok.isAdmin());
        check("B9 틀린 비밀번호", MemberService.match(m, "abcd", "Abcd123?") == null);
        check("B9 빈 비밀번호·null", MemberService.match(m, "abcd", "") == null && MemberService.match(m, "abcd", null) == null);
        check("B9 없는 아이디", MemberService.match(null, "abcd", "Abcd123!") == null);
        check("B9 없는 아이디 + 가짜 해시의 글자", MemberService.match(null, "abcd", "no-such-member") == null);
        check("B10 대소문자만 다른 아이디", MemberService.match(m, "ABCD", "Abcd123!") == null);
        m.setPasswordHash(BCrypt.hashpw("a".repeat(64), BCrypt.gensalt(4)));
        check("B4 64자 로그인", MemberService.match(m, "abcd", "a".repeat(64)) != null && MemberService.match(m, "abcd", "a".repeat(63)) == null);
        m.setPasswordHash(BCrypt.hashpw("a".repeat(72), BCrypt.gensalt(4)));
        check("B9 72바이트 넘는 비밀번호는 비교하지 않음", MemberService.match(m, "abcd", "a".repeat(72) + "b") == null);
        for (String hash : new String[] {null, "", "1234", "$2a$10$short", "$2y$10$" + "a".repeat(53), "$2a$99$" + "a".repeat(53), "x".repeat(60)}) {
            m.setPasswordHash(hash);
            check("W5 깨진 해시 " + hash, MemberService.match(m, "abcd", "Abcd123!") == null);
        }
        check("B18 ADMIN만 관리자", new LoginMember(1, "a", "b", "ADMIN").isAdmin() && !new LoginMember(1, "a", "b", "admin").isAdmin() && !new LoginMember(1, "a", "b", null).isAdmin());
    }

    private static JoinForm form(String id, String pw, String pw2, String nick) {
        return MemberService.check(id, pw, pw2, nick);
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "통과 " : "실패 ") + name);
        if (!ok) {
            failures++;
        }
    }
}
