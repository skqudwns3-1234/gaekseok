package com.boxoffice.controller;

import java.io.IOException;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

// 로그아웃 : /logout, POST만 받음 (FR-11)
// 링크(GET)면 브라우저가 미리 여는 것만으로 로그아웃될 수 있기 때문
// doGet이 없으므로 GET은 405
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // 1. 세션이 있으면 무효화
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        // 2. 홈으로 redirect
        response.sendRedirect(request.getContextPath() + "/");
    }
}
