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

/** 영화 찾기 (03_movies, FR-06) — /movies?q=&genre=&nation=&year=&sort=&page= */
@WebServlet("/movies")
public class MovieListServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient MovieService service = new MovieService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        MovieSearch search = MovieSearch.of(request.getParameter("q"), request.getParameter("genre"),
                request.getParameter("nation"), request.getParameter("year"),
                request.getParameter("sort"), request.getParameter("page"));
        try {
            request.setAttribute("list", service.list(search));
        } catch (SQLException e) {
            log("[영화 찾기] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        request.getRequestDispatcher("/WEB-INF/views/movies.jsp").forward(request, response);
    }
}
