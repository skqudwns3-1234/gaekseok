package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.dto.MovieSearch;
import com.boxoffice.service.WatchService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 관람 기록 목록 (05_watch-wish, FR-12·18) */
@WebServlet("/my/watched")
public class WatchListServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient WatchService service = new WatchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // 쪽 번호를 다듬는 규칙을 영화 찾기와 같이 쓴다 (글자·음수 → 1쪽)
            int page = MovieSearch.of(null, null, null, null, null, request.getParameter("page")).getPage();
            request.setAttribute("watch", service.list(MyPage.memberId(request), page));
            MyPage.takeFlash(request);
        } catch (SQLException e) {
            log("[관람 기록] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        request.getRequestDispatcher("/WEB-INF/views/my/watched.jsp").forward(request, response);
    }
}
