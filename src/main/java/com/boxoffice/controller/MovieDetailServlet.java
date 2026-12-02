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

/** 영화 상세 + 흥행 추이 (03_movies, FR-07) — /movies/detail?code=12345678 */
@WebServlet("/movies/detail")
public class MovieDetailServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient MovieService service = new MovieService();
    private final transient WatchService watchService = new WatchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            MovieDetailPage page = service.detail(request.getParameter("code"));
            if (page == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);  // EX-09
                return;
            }
            request.setAttribute("detail", page);
            HttpSession session = request.getSession(false);
            LoginMember member = session == null ? null : (LoginMember) session.getAttribute(LoginMember.SESSION_KEY);
            if (member != null) {
                mine(request, member.getMemberId(), page.getMovie().getMovieCd());
            }
        } catch (SQLException e) {
            log("[영화 상세] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        request.getRequestDispatcher("/WEB-INF/views/movie-detail.jsp").forward(request, response);
    }

    /** 내 찜·기록만 못 읽었으면 상세는 그대로 보이고 버튼만 숨긴다 (05 X3) */
    private void mine(HttpServletRequest request, int memberId, String code) {
        try {
            request.setAttribute("my", watchService.mine(memberId, code));
        } catch (SQLException e) {
            log("[영화 상세] 내 찜·기록 읽기 실패: " + e.getMessage(), e);
            request.setAttribute("myError", true);
        }
    }
}
