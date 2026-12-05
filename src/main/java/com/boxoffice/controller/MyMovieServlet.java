package com.boxoffice.controller;

import java.io.IOException;

import com.boxoffice.service.WatchService;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 로그인 뒤 영화 상세로 돌아오는 주소 : /my/movie?code=12345678
// 로그인하지 않고 "보고 싶어요"를 누르면 여기로 옴 → LoginFilter가 로그인 화면으로 → 로그인하면 다시 여기 → 그 영화 상세
@WebServlet("/my/movie")
public class MyMovieServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String code = request.getParameter("code");
        // 1. 영화 코드가 숫자 8자리가 아니면 404
        if (!WatchService.isCode(code)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        // 2. 그 영화 상세로 redirect
        response.sendRedirect(request.getContextPath() + "/movies/detail?code=" + code);
    }
}
