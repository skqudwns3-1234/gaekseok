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

// 관람 기록 목록 화면 : /my/watched?page= (FR-12, FR-18)
@WebServlet("/my/watched")
public class WatchListServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient WatchService service = new WatchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // 1. 쪽 번호 정리 : 영화 찾기와 같은 규칙 (글자·음수 → 1쪽)
            int page = MovieSearch.of(null, null, null, null, null, request.getParameter("page")).getPage();
            // 2. 내 기록 목록을 조회해 request 객체에 저장
            request.setAttribute("watch", service.list(MyPage.memberId(request), page));
            // 3. 세션에 담아 둔 안내 꺼내기
            MyPage.takeFlash(request);
        } catch (SQLException e) {
            // DB 오류 : 원인은 서버 로그에만 남기고 화면에는 안내 문구
            log("[관람 기록] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        // 4. watched.jsp로 포워딩
        request.getRequestDispatcher("/WEB-INF/views/my/watched.jsp").forward(request, response);
    }
}
