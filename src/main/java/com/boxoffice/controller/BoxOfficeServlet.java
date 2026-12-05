package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.service.BoxOfficeService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// 날짜별 박스오피스 화면 : /boxoffice?date=yyyy-MM-dd (FR-04)
// 날짜가 이상하면 오류 화면 대신 볼 수 있는 날짜와 안내 표시 (EX-04)
@WebServlet("/boxoffice")
public class BoxOfficeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 서비스 객체 : 요청마다 바뀌는 값이 없어 필드로 한 번만 생성
    private final transient BoxOfficeService service = new BoxOfficeService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            // 1. 주소의 date로 그날 순위표를 조회해 request 객체에 저장
            request.setAttribute("box", service.load(request.getParameter("date")));
        } catch (SQLException e) {
            // DB 오류 : 원인은 서버 로그에만 남기고 화면에는 안내 문구
            log("[날짜별] 박스오피스 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        // 2. boxoffice.jsp로 포워딩
        request.getRequestDispatcher("/WEB-INF/views/boxoffice.jsp").forward(request, response);
    }
}
