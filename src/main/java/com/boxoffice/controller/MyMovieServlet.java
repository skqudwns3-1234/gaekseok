package com.boxoffice.controller;

import java.io.IOException;

import com.boxoffice.service.WatchService;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 로그인하고 영화 상세로 돌아오는 곳 (05_watch-wish, Y2).
 * 로그인하지 않고 "보고 싶어요"를 누르면 여기로 온다 → LoginFilter가 로그인 화면으로 → 로그인하면 다시 여기 → 그 영화 상세.
 */
@WebServlet("/my/movie")
public class MyMovieServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String code = request.getParameter("code");
        if (!WatchService.isCode(code)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.sendRedirect(request.getContextPath() + "/movies/detail?code=" + code);
    }
}
