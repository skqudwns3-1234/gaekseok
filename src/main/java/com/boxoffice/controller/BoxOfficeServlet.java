package com.boxoffice.controller;

import java.io.IOException;
import java.sql.SQLException;

import com.boxoffice.service.BoxOfficeService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 날짜별 박스오피스 (02_boxoffice, FR-04) — /boxoffice?date=yyyy-MM-dd
 * 날짜가 이상하면 오류 화면 대신 볼 수 있는 날짜와 안내를 보여 준다 (EX-04).
 */
@WebServlet("/boxoffice")
public class BoxOfficeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 요청마다 달라지는 값을 두지 않는 객체라 필드로 둔다
    private final transient BoxOfficeService service = new BoxOfficeService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("box", service.load(request.getParameter("date")));
        } catch (SQLException e) {
            log("[날짜별] 박스오피스 읽기 실패: " + e.getMessage(), e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("dbError", true);
        }
        request.getRequestDispatcher("/WEB-INF/views/boxoffice.jsp").forward(request, response);
    }
}
