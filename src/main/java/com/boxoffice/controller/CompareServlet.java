package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.service.CompareService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 흥행 비교 화면 : /compare?codes=A,B,C&metric=acc&add= (FR-08)
// 검색 파라미터 이름이 q면 상단 검색칸에도 나타나므로 add로 사용
@WebServlet("/compare")
public class CompareServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient CompareService service = new CompareService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // 1. 고른 영화와 기준으로 비교 자료를 조회해 request 객체에 저장
            request.setAttribute("cmp", service.load(request.getParameter("codes"), request.getParameter("metric"), request.getParameter("add")));
        } catch (SQLException e) {
            // DB 오류 : 원인은 서버 로그에만 남기고 화면에는 안내 문구
            log("[흥행 비교] 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        // 2. compare.jsp로 포워딩
        request.getRequestDispatcher("/WEB-INF/views/compare.jsp").forward(request, response);
    }
}
