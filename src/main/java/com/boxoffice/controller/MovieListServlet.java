package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.dto.MovieSearch;
import com.boxoffice.service.MovieService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 영화 찾기 화면 : /movies?q=&genre=&nation=&year=&sort=&page= (FR-06)
@WebServlet("/movies")
public class MovieListServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient MovieService service = new MovieService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 1. 주소의 검색 조건을 MovieSearch로 묶기
        MovieSearch search = MovieSearch.of(request.getParameter("q"), request.getParameter("genre"),
                request.getParameter("nation"), request.getParameter("year"),
                request.getParameter("sort"), request.getParameter("page"));
        try {
            // 2. 조건에 맞는 영화 목록을 조회해 request 객체에 저장
            request.setAttribute("list", service.list(search));
        } catch (SQLException e) {
            // DB 오류 : 원인은 서버 로그에만 남기고 화면에는 안내 문구
            log("[영화 찾기] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        // 3. movies.jsp로 포워딩
        request.getRequestDispatcher("/WEB-INF/views/movies.jsp").forward(request, response);
    }
}
