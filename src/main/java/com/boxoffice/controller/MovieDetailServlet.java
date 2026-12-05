package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.dto.LoginMember;
import com.boxoffice.dto.MovieDetailPage;
import com.boxoffice.service.MovieService;
import com.boxoffice.service.WatchService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

// 영화 상세 + 흥행 추이 화면 : /movies/detail?code=12345678 (FR-07)
@WebServlet("/movies/detail")
public class MovieDetailServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient MovieService service = new MovieService();
    private final transient WatchService watchService = new WatchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // 1. 주소의 code로 영화 상세 조회
            MovieDetailPage page = service.detail(request.getParameter("code"));
            if (page == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);  // 없는 영화 : 404 (EX-09)
                return;
            }
            // 2. JSP에서 쓸 수 있도록 request 객체에 저장
            request.setAttribute("detail", page);
            // 3. 로그인한 회원이면 내 찜·기록도 조회
            HttpSession session = request.getSession(false);
            LoginMember member = session == null ? null : (LoginMember) session.getAttribute(LoginMember.SESSION_KEY);
            if (member != null) {
                mine(request, member.getMemberId(), page.getMovie().getMovieCd());
            }
        } catch (SQLException e) {
            // DB 오류 : 원인은 서버 로그에만 남기고 화면에는 안내 문구
            log("[영화 상세] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        // 4. movie-detail.jsp로 포워딩
        request.getRequestDispatcher("/WEB-INF/views/movie-detail.jsp").forward(request, response);
    }

    // 내 찜·기록 조회 : 실패해도 상세는 그대로 보여 주고 버튼만 숨김
    private void mine(HttpServletRequest request, int memberId, String code) {
        try {
            request.setAttribute("my", watchService.mine(memberId, code));
        } catch (SQLException e) {
            log("[영화 상세] 내 찜·기록 읽기 실패: " + e.getMessage(), e);
            request.setAttribute("myError", true);
        }
    }
}
