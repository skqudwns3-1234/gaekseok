package com.boxoffice.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.text.Normalizer;
import java.util.logging.Logger;

import org.mindrot.jbcrypt.BCrypt;

import com.boxoffice.dao.MemberDao;
import com.boxoffice.dto.JoinForm;
import com.boxoffice.dto.LoginMember;
import com.boxoffice.dto.Member;
import com.boxoffice.util.DBUtil;

/** 회원가입·로그인 (04_member, FR-10·11, BR-15). 비밀번호 원문은 이 클래스의 메서드 안에서만 쓰고 남기지 않는다 */
public class MemberService {

    private static final Logger LOG = Logger.getLogger(MemberService.class.getName());

    private static final int DUPLICATE = 1062;
    private static final String LOGIN_ID = "[a-z0-9]{4,20}";
    /** 공백을 뺀 ASCII 글자. 한글·이모지는 jBCrypt가 72바이트까지만 보아 뒤가 버려지므로 받지 않는다 (RQ20) */
    private static final String PASSWORD = "[!-~]{8,64}";

    /** jBCrypt 0.4가 읽을 수 있는 해시의 모양 */
    private static final String HASH = "\\$2a\\$(0[4-9]|[12][0-9]|30)\\$[./A-Za-z0-9]{53}";

    /** 없는 아이디일 때도 똑같이 한 번 비교해 응답 시간으로 아이디가 있는지 드러나지 않게 한다 (L7) */
    private static final String DUMMY_HASH = BCrypt.hashpw("no-such-member", BCrypt.gensalt());

    private final MemberDao memberDao = new MemberDao();

    /** 입력 검사 (EX-16·29). 안내가 하나도 없으면 가입할 수 있다 */
    public static JoinForm check(String loginId, String password, String password2, String nickname) {
        JoinForm form = new JoinForm();
        form.setLoginId(strip(loginId));
        form.setNickname(Normalizer.normalize(strip(nickname), Normalizer.Form.NFC));

        if (form.getLoginId().isEmpty()) {
            form.setLoginIdError("아이디를 적어 주세요.");
        } else if (!form.getLoginId().matches(LOGIN_ID)) {
            form.setLoginIdError("아이디는 영문 소문자와 숫자로 4~20자예요.");
        }
        if (password == null || password.isEmpty()) {
            form.setPasswordError("비밀번호를 적어 주세요.");
        } else if (!password.matches(PASSWORD)) {
            form.setPasswordError("비밀번호는 영문·숫자·특수문자로 8~64자예요. 공백은 쓸 수 없어요.");
        } else if (password2 == null || password2.isEmpty()) {
            form.setPassword2Error("비밀번호를 한 번 더 적어 주세요.");
        } else if (!password.equals(password2)) {
            form.setPassword2Error("비밀번호가 서로 달라요.");
        }
        form.setNicknameError(nicknameError(form.getNickname()));
        return form;
    }

    private static String strip(String value) {
        return value == null ? "" : value.strip();
    }

    private static String nicknameError(String nickname) {
        if (nickname.isEmpty()) {
            return "닉네임을 적어 주세요.";
        }
        // 이모지는 글자 두 개로 이루어져 있어 length()가 아니라 코드 포인트로 센다 (DB의 VARCHAR(10)과 같음)
        int length = nickname.codePointCount(0, nickname.length());
        if (length < 2 || length > 10) {
            return "닉네임은 2~10자예요.";
        }
        // 줄바꿈 같은 제어 글자, 글자 방향을 뒤집는 글자, 안 보이는 글자뿐인 이름은 받지 않는다
        if (nickname.matches("(?s).*[\\p{Cc}\\p{Zl}\\p{Zp}\\u202A-\\u202E\\u2066-\\u2069].*") || nickname.matches("[\\p{Z}\\p{C}]+")) {
            return "닉네임에 쓸 수 없는 글자가 있어요.";
        }
        return null;
    }

    /**
     * 가입하고 로그인한 회원을 돌려준다 (L10). check를 통과한 값만 받는다.
     *
     * @return 같은 아이디가 이미 있으면 null — 동시에 가입해도 DB의 UNIQUE가 한 명만 받는다 (B6)
     */
    public LoginMember join(JoinForm form, String password) throws SQLException {
        if (!form.isValid() || !password.matches(PASSWORD)) {
            throw new IllegalArgumentException("검사를 통과하지 않은 가입 값");
        }
        Member m = new Member();
        m.setLoginId(form.getLoginId());
        m.setNickname(form.getNickname());
        m.setPasswordHash(BCrypt.hashpw(password, BCrypt.gensalt()));
        try (Connection conn = DBUtil.getConnection()) {
            int id = memberDao.insert(conn, m);
            return new LoginMember(id, m.getLoginId(), m.getNickname(), "USER");
        } catch (SQLException e) {
            if (e.getErrorCode() == DUPLICATE) {
                return null;
            }
            throw e;
        }
    }

    /** 로그인. 맞지 않으면 null — 아이디와 비밀번호 중 어느 쪽인지 알리지 않는다 (EX-17) */
    public LoginMember login(String loginId, String password) throws SQLException {
        String id = strip(loginId);
        Member found = null;
        if (id.matches(LOGIN_ID)) {
            try (Connection conn = DBUtil.getConnection()) {
                found = memberDao.findByLoginId(conn, id);
            }
        }
        return match(found, id, password);
    }

    /** DB 없이 확인할 수 있게 나눔 (src/test) */
    static LoginMember match(Member found, String id, String password) {
        if (found != null && (found.getPasswordHash() == null || !found.getPasswordHash().matches(HASH))) {
            // SQL로 직접 넣은 회원처럼 해시가 깨져 있으면 jBCrypt가 예외를 내므로 없는 회원으로 다룬다 (W5). 값은 남기지 않는다
            LOG.warning("[로그인] 회원 번호 " + found.getMemberId() + "의 비밀번호 해시를 읽을 수 없음");
            found = null;
        }
        // 72바이트를 넘는 비밀번호는 앞부분만 같아도 맞다고 나오므로 규칙에 맞는 것만 비교한다
        boolean usable = password != null && password.matches(PASSWORD);
        boolean same = BCrypt.checkpw(usable ? password : "", found == null ? DUMMY_HASH : found.getPasswordHash());
        if (!usable || !same || found == null || !found.getLoginId().equals(id)) {
            return null;
        }
        return new LoginMember(found.getMemberId(), found.getLoginId(), found.getNickname(), found.getRole());
    }
}
