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

// 홈 화면 : 첫 주소(/gaekseok/)에서 가장 최근 박스오피스 표시 (FR-05)
// 주소를 ""(빈 문자열)로 둔 이유 : 첫 주소 하나만 받기 위함
// "/"로 적으면 Tomcat 기본 서블릿 자리를 차지해, CSS·JS 같은 파일 요청과 없는 주소까지
// 모두 이 서블릿이 받아 홈 HTML을 돌려줌 (개발 중 실제로 확인)
@WebServlet("")
public class HomeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L; // Eclipse 노란 경고 없애기 : HttpServlet이 Serializable

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성 (서블릿 객체 하나를 여러 요청이 같이 사용)
    private final transient BoxOfficeService service = new BoxOfficeService();
    private final transient WishService wishService = new WishService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            // 1. 가장 최근 박스오피스와 최근 관객 돌파 조회
            BoxOfficePage box = service.load(null);
            box.setNews(service.recentMilestones());
            // 2. JSP에서 쓸 수 있도록 request 객체에 저장
            request.setAttribute("box", box);
            // 3. 로그인한 회원이면 종료 임박 카드도 조회
            alerts(request);
        } catch (SQLException e) {
            // DB 오류 : 원인(DBUtil 머리말)은 서버 로그에만 남기고 화면에는 안내 문구
            log("[홈] 박스오피스 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }

        // 4. home.jsp로 포워딩 : 메서드의 마지막 줄이라 뒤에 이어지는 코드 없음
        // 중간에서 forward·redirect하는 서블릿은 바로 뒤에 return을 둠
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }

    // 종료 임박 카드 조회 : 로그인했을 때만, 못 읽으면 홈은 그대로 두고 카드만 숨김 (FR-14)
    private void alerts(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        LoginMember member = session == null ? null : (LoginMember) session.getAttribute(LoginMember.SESSION_KEY);
        if (member == null) {
            return;
        }
        try {
            List<WishRow> wishes = wishService.list(member.getMemberId());
            if (wishes.isEmpty()) {
                request.setAttribute("noWish", true);  // 기능이 있다는 것을 알리는 한 줄
            } else {
                request.setAttribute("alerts", WishService.alerts(wishes, WatchService.today()));
            }
        } catch (SQLException e) {
            log("[홈] 종료 임박 읽기 실패: " + e.getMessage(), e);
        }
    }
}
