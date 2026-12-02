package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.boxoffice.dto.BoxOfficePage;
import com.boxoffice.dto.LoginMember;
import com.boxoffice.dto.WishRow;
import com.boxoffice.service.BoxOfficeService;
import com.boxoffice.service.WatchService;
import com.boxoffice.service.WishService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 첫 주소(/gaekseok/) — 가장 최근 박스오피스 (02_boxoffice, FR-05). 0-5의 DB 연결 확인 화면을 바꿨다.
 *
 * 주소를 ""(빈 문자열)로 둔 이유: 첫 주소 하나만 받는다.
 * "/"로 적으면 Tomcat 기본 Servlet 자리를 차지해, CSS·JS 같은 파일 요청과 없는 주소까지
 * 모두 이 Servlet이 받아 홈 HTML을 돌려준다 (0-5 W1에서 실제로 확인).
 */
@WebServlet("")
public class HomeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L; // Eclipse 노란 경고 없애기 (HttpServlet이 Serializable)

    // 요청마다 달라지는 값을 두지 않는 객체만 필드로 둔다 — Servlet 객체 하나를 여러 요청이 같이 쓰기 때문 (W5)
    private final transient BoxOfficeService service = new BoxOfficeService();
    private final transient WishService wishService = new WishService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            BoxOfficePage box = service.load(null);
            box.setNews(service.recentMilestones());
            request.setAttribute("box", box);
            alerts(request);
        } catch (SQLException e) {
            // 원인(0-3 DBUtil 머리말)은 서버 로그에만, 화면에는 안내 문구만 (W2)
            log("[홈] 박스오피스 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }

        // forward가 메서드의 마지막 줄 — 뒤에 이어지는 코드가 없다 (W4).
        // 중간에서 forward·redirect하는 Servlet은 바로 뒤에 return을 둔다
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }

    /** 로그인했으면 종료 임박 카드 (07). 못 읽으면 홈은 그대로 두고 카드만 숨긴다 */
    private void alerts(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        LoginMember member = session == null ? null : (LoginMember) session.getAttribute(LoginMember.SESSION_KEY);
        if (member == null) {
            return;
        }
        try {
            List<WishRow> wishes = wishService.list(member.getMemberId());
            if (wishes.isEmpty()) {
                request.setAttribute("noWish", true);  // 기능이 있다는 것을 알리는 한 줄 (07 Q2)
            } else {
                request.setAttribute("alerts", WishService.alerts(wishes, WatchService.today()));
            }
        } catch (SQLException e) {
            log("[홈] 종료 임박 읽기 실패: " + e.getMessage(), e);
        }
    }
}
