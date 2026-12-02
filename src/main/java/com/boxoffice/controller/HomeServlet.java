package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.dto.BoxOfficePage;
import com.boxoffice.service.BoxOfficeService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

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

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            BoxOfficePage box = service.load(null);
            box.setNews(service.recentMilestones());
            request.setAttribute("box", box);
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
}
