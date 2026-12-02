package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.service.CompareService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 흥행 비교 (06_compare, FR-08) — /compare?codes=A,B,C&metric=acc&add=. 검색 이름이 q면 머리 검색칸에도 나타나 add로 둔다 (V1) */
@WebServlet("/compare")
public class CompareServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient CompareService service = new CompareService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("cmp", service.load(request.getParameter("codes"), request.getParameter("metric"), request.getParameter("add")));
        } catch (SQLException e) {
            log("[흥행 비교] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        request.getRequestDispatcher("/WEB-INF/views/compare.jsp").forward(request, response);
    }
}
